const roles = require('../../../utils/roles');
const api = require('../../../utils/merchant/api');
const ui = require('../../utils/ui');

Component({
  properties: {
    active: {
      type: Boolean,
      observer(active) {
        if (active) this.refresh();
      }
    }
  },
  data: { loading: true },
  pageLifetimes: {
    show() {
      if (this.data.active) this.refresh();
    }
  },
  methods: {
    onboarding: ui.onboarding,
    openRolePicker() { roles.openPicker('merchant'); },
    async refresh() {
      this.setData({ loading: true, error: '', blocked: '', loggedIn: !!api.token() });
      try {
        if (!api.token()) {
          this.setData({ blocked: '请先使用微信登录', store: null, revision: null });
          return;
        }
        const profile = await api.request('/profile');
        this.setData({ ...profile, minimumOrder: (Number(profile.store?.minimumOrderCents || 0) / 100).toFixed(2) });
      } catch (error) {
        this.setData({ error: error.message, loggedIn: !!api.token() });
      } finally {
        this.setData({ loading: false });
      }
    },
    shop() { ui.go('/merchant/pages/onboarding/index?edit=1'); },
    async orderingCode() {
      if (this.data.codeLoading) return;
      this.setData({ codeLoading: true, codeError: '' });
      try {
        const image = await api.photo('/profile/ordering-code');
        wx.previewImage({ current: image, urls: [image] });
      } catch (error) {
        this.setData({ codeError: '暂时无法获取点餐码，请稍后重试。若仍失败，请联系管理员。' });
      } finally {
        this.setData({ codeLoading: false });
      }
    },
    devices() { ui.go('/merchant/pages/devices/index'); },
    inputMinimumOrder(event) { this.setData({ minimumOrder: event.detail.value, minimumOrderError: '' }); },
    async saveMinimumOrder() {
      if (this.data.saving) return;
      this.setData({ saving: true, minimumOrderError: '' });
      try {
        const minimumOrderCents = ui.cents(this.data.minimumOrder, true);
        await api.request('/profile/minimum-order', { minimumOrderCents }, 'PUT');
        this.setData({ minimumOrder: (minimumOrderCents / 100).toFixed(2) });
        wx.showToast({ title: '起送价已保存', icon: 'success' });
      } catch (error) {
        this.setData({ minimumOrderError: error.message });
      } finally {
        this.setData({ saving: false });
      }
    },
    business() {
      ui.action(this, async () => {
        const open = this.data.store.businessStatus !== 'STORE_OPEN';
        if (!await ui.confirm(open ? '开始营业' : '确认打烊', open ? '营业后用户可下单。' : '打烊后暂停新单，已有订单仍可处理。')) return;
        await api.request('/profile/business-status', { open }, 'PUT');
        await this.refresh();
      });
    },
    logout() {
      ui.action(this, async () => {
        if (!await ui.confirm('退出登录', '下次打开工作台时需重新登录。')) return;
        await api.logout();
        roles.forget('merchant');
        wx.reLaunch({ url: '/merchant/pages/onboarding/index' });
      });
    }
  }
});
