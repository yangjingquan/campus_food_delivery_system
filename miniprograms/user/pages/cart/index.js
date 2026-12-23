const api = require('../../utils/api');
const delivery = require('../../utils/delivery-hours');
const cart = require('../../utils/cart');
const display = require('../../utils/display');
const { showDialog, dialogEvents } = require('../../utils/dialog');
const { openCheckout } = require('../../utils/navigation');

Page({
  ...require('../../utils/option-sheet').actions,
  ...dialogEvents,
  data: {
    deliveryClosed: false,
    groups: [], checkoutCount: 0, feeText: '¥0.00', foodText: '¥0.00', totalText: '¥0.00',
    cartCount: 0, loading: true, loadError: ''
  },
  ...delivery.lifecycle,
  async load() {
    this.setData({ loading: true, loadError: '' });
    try {
      if (cart.read().length) {
        const [config, { data }] = await Promise.all([
          getApp().getConfig(true), api.get('/catalog', { auth: false })
        ]);
        delivery.watch(this, config);
        this.config = config;
        this.merchants = new Map(data.merchants.map(merchant => [merchant.id, merchant]));
      }
      this.refreshCart();
      this.setData({ loading: false });
    } catch (error) { this.setData({ loading: false, loadError: error.message }); }
  },
  refreshCart() {
    const items = cart.read();
    const fee = merchantId => cart.feeRule(this.merchants?.get(merchantId), this.config);
    const groups = cart.groups(items).map(group => {
      const merchant = this.merchants.get(group.merchantId);
      const canOrder = delivery.canOrder(this, merchant);
      const lines = cart.review(group.items, merchant?.products || []).map(item => ({
        ...item, picture: display.photo(item.photoPath, item.artwork), fallback: display.illustration(item.artwork)
      }));
      const { foodCents, boxFeeCents } = cart.totals(lines, 0);
      const shortfall = (merchant?.minimumOrderCents || 0) - foodCents;
      return {
        ...group, items: lines, needsReview: lines.some(item => item.issue),
        canOrder, eligible: canOrder && shortfall <= 0 && !lines.some(item => item.issue),
        shortfallText: shortfall > 0 ? display.money(shortfall) : '',
        boxText: boxFeeCents ? display.money(boxFeeCents) : ''
      };
    });
    const eligibleGroups = groups.filter(group => group.eligible);
    const { totals, byMerchant } = cart.quoteGroups(eligibleGroups, fee, 'delivery', this.config?.additionalMerchantFeeCents);
    for (const group of eligibleGroups) {
      const amounts = byMerchant.get(group.merchantId);
      group.feeText = display.money(amounts.deliveryFeeCents);
      group.additional = amounts.additional;
    }
    this.setData({
      groups, checkoutCount: eligibleGroups.length,
      foodText: display.money(totals.foodCents), feeText: display.money(totals.deliveryFeeCents),
      boxText: totals.boxFeeCents ? display.money(totals.boxFeeCents) : '',
      totalText: display.money(totals.totalCents),
      cartCount: items.reduce((sum, item) => sum + item.quantity, 0)
    });
  },
  imageError(event) {
    const { group, index } = event.currentTarget.dataset;
    this.setData({ [`groups[${group}].items[${index}].picture`]: this.data.groups[group].items[index].fallback });
  },
  change(event) { this.changeLine(event); },
  clear() {
    showDialog(this, { title: '清空购物车', content: '确定移除购物车内的所有餐品吗？', cancel: true, destructive: true, confirmText: '清空' }, () => {
      cart.save([]);
      this.refreshCart();
    });
  },
  checkout() {
    if (this.data.loading || this.data.loadError || !this.data.checkoutCount || delivery.closed(this)) return;
    const merchantIds = this.data.groups.filter(group => group.eligible).map(group => group.merchantId);
    if (cart.read(merchantIds).length > 50) return wx.showToast({ title: '单次最多结算 50 行餐品', icon: 'none' });
    return openCheckout(merchantIds);
  },
  openStore(event) { wx.navigateTo({ url: `/pages/store/index?id=${event.currentTarget.dataset.id}` }); },
  openHome() { wx.switchTab({ url: '/pages/home/index' }); }
});
