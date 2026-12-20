const { register } = require('../../utils/page');
const api = require('../../../utils/merchant/api');
const ui = require('../../utils/ui');

register({
  data: { loading: true },
  onLoad(options) { this.id = options.id; },
  onShow() { this.refresh(); },
  onPullDownRefresh() { this.refresh().finally(() => wx.stopPullDownRefresh()); },

  async refresh() {
    this.setData({ loading: true, error: '' });
    try {
      const order = await api.request(ui.orderPath(this.id));
      const remaining = order.paidCents - order.refundedCents;
      const foodRemaining = order.foodCents - order.foodRefundedCents;
      this.setData({
        order, remaining, foodRemaining,
        amounts: {
          boxFee: ui.money(order.boxFeeCents || 0),
          paid: ui.money(order.paidCents), delivery: ui.money(order.deliveryCents),
          food: ui.money(order.foodCents), refunded: ui.money(order.refundedCents),
          remaining: ui.money(remaining), foodRemaining: ui.money(foodRemaining),
          settled: order.merchantSettledCents == null ? '' : ui.money(order.merchantSettledCents)
        },
        paidAt: ui.date(order.paidAt),
        arrivedAt: order.arrivedAt ? ui.date(order.arrivedAt) : '',
        deadline: ui.date(order.acceptDeadlineAt), acceptExpired: Date.now() >= order.acceptDeadlineAt,
        lines: order.lines.map(item => ({ ...item, amount: ui.money(item.amountCents) })),
        aftersales: order.aftersales.map(item => ({
          ...item, amount: ui.money(item.amountCents),
          boxRefund: item.boxRefundCents ? ui.money(item.boxRefundCents) : '',
          deliveryRefund: item.deliveryRefundCents ? ui.money(item.deliveryRefundCents) : '',
          time: ui.date(item.createdAt),
          offlineTime: item.offlineActualAt ? ui.date(item.offlineActualAt) : ''
        })),
        events: order.events.map(item => ({ ...item, time: ui.date(item.createdAt) }))
      });
    } catch (error) {
      this.setData({ error: error.message });
    } finally {
      this.setData({ loading: false });
    }
  },

  status(event) {
    const { action } = event.currentTarget.dataset;
    ui.action(this, async () => {
      if (!await ui.confirm(...ui.fulfillmentConfirmation(action))) return;
      await api.request(ui.orderPath(this.id) + '/status', { action }, 'POST');
      await this.refresh();
      if (action === 'accept') wx.showToast({ title: '接单成功，小票已排队', icon: 'none' });
    });
  },

  ticket() { ui.go('/merchant/pages/ticket/index?id=' + encodeURIComponent(this.id)); },
  map() { ui.go('/merchant/pages/map/index?id=' + encodeURIComponent(this.id)); },
  phone() { wx.makePhoneCall({ phoneNumber: this.data.order.delivery.phone }); },
  noop() {},
  async previewAftersalePhoto(event) {
    const id = event.currentTarget.dataset.id;
    try {
      const image = await api.photo('/aftersales/' + encodeURIComponent(id) + '/photo');
      wx.previewImage({ current: image, urls: [image] });
    } catch (error) {
      wx.showToast({ title: error.message || '暂时无法查看凭证图片', icon: 'none' });
    }
  },

  startRefund(event) {
    const { action, id } = event.currentTarget.dataset;
    const refund = this.data.aftersales.find(item => item.id === id);
    this.setData({
      refundForm: {
        action, refundId: id || '', type: refund ? refund.type : 'full',
        amount: refund && refund.type === 'partial' ? ((refund.foodRefundCents ?? refund.amountCents) / 100).toFixed(2) : '',
        reason: '', restoreStock: false, requestKey: 'rf_' + Date.now() + '_' + Math.random().toString(36).slice(2)
      },
      formError: ''
    });
  },
  cancelRefund() { if (!this.data.saving) this.setData({ refundForm: null, formError: '' }); },
  input(event) { this.setData({ ['refundForm.' + event.currentTarget.dataset.field]: event.detail.value }); },
  type(event) { this.setData({ 'refundForm.type': Number(event.detail.value) ? 'partial' : 'full' }); },
  restore(event) { this.setData({ 'refundForm.restoreStock': event.detail.value }); },
  submitRefund() {
    ui.action(this, async () => {
      const { action, refundId, type, amount, reason, restoreStock, requestKey } = this.data.refundForm;
      const body = { action, refundId, requestKey, reason: reason.trim() };
      if (['reject', 'negotiate'].includes(action) && !body.reason) throw new Error('请填写处理原因');
      const submitsMoney = ['approve', 'negotiate'].includes(action);
      if (submitsMoney) {
        body.type = type;
        body.amountCents = type === 'full' ? this.data.remaining : ui.cents(amount);
        body.restoreStock = restoreStock;
        if (body.amountCents <= 0 || body.amountCents > this.data.remaining ||
            (type === 'partial' && body.amountCents > this.data.foodRemaining)) {
          throw new Error('退款金额超出可退范围');
        }
      }
      const title = { approve: '同意退款', negotiate: '提交协商退款', reject: '拒绝退款', end: '结束售后' }[action];
      const totalRefund = type === 'partial'
        ? body.amountCents + (this.data.order.partialDeliveryRefundCents || 0) : body.amountCents;
      if (!await ui.confirm(title, submitsMoney ? '确认提交 ' + ui.money(totalRefund) + ' 的退款。以渠道结果为准。' : '确认提交本次售后处理结果。')) return;
      await api.request(ui.orderPath(this.id) + '/refund', body, 'POST');
      this.setData({ refundForm: null });
      await this.refresh();
    });
  }
});
