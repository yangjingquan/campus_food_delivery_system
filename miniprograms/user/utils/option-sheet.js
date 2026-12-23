const api = require('./api');
const delivery = require('./delivery-hours');
const cart = require('./cart');
const options = require('./options');
const { money, photo } = require('./display');

function sheet(product, selected, line, preview = false) {
  const result = options.quote(product, selected);
  const quantity = line?.quantity || 1;
  return {
    ...result, product, selected, quantity, preview, editing: !!line,
    picture: product.picture || photo(product.photoPath, product.artwork),
    boxFeeText: product.boxFeeCents ? money(product.boxFeeCents) : '',
    unit: money(result.priceCents), total: money(result.priceCents * quantity)
  };
}

function availableSelections(product, choices = []) {
  return choices.filter(c => product.optionGroups?.some(g => g.name === c.group &&
    g.options.some(o => !o.soldOut && o.id === c.id && o.name === c.name))).map(c => c.id);
}

function findRow(items, data) {
  return items.find(row => data.key ? row.lineKey === data.key : row.productId === data.id);
}

function store(page, row) {
  return page.data.merchant || page.merchants.get(row.merchantId);
}

const picker = {
  holdOptions() {},
  closeOptions() {
    if (!this.data.checkingOptions) this.setData({ optionSheet: null });
  },
  selectOption(event) {
    if (this.data.checkingOptions || !this.data.optionSheet) return;
    const current = this.data.optionSheet;
    const selected = options.toggle(current.groups, current.selected, event.currentTarget.dataset.id);
    this.setData({ optionSheet: sheet(current.product, selected, this.editingLine, current.preview) });
  }
};

const actions = {
  ...picker,
  chooseOptions(event) {
    const data = event.currentTarget.dataset;
    const row = data.edit ? findRow(cart.read(null, this.data.fulfillmentType), data) : null;
    if (data.edit && !row) return;
    const merchant = store(this, row);
    const product = merchant?.products.find(p => p.id === data.id);
    if (!product || !delivery.canOrder(this, merchant)) return wx.showToast({ title: '门店暂停接单或餐品已下架', icon: 'none' });
    this.editingLine = row;
    this.optionMerchant = merchant.id;
    const selected = row ? availableSelections(product, row.choices) : options.defaults(product);
    const optionSheet = sheet(product, selected, row);
    if (row && selected.length < (row.choices || []).length) {
      optionSheet.warning = '部分选项已变更或售罄，请确认新的组合。原选择 ' + options.summary(row.choices);
    }
    this.setData({ optionSheet });
  },
  async saveOptions() {
    const { optionSheet: current, fulfillmentType: mode, checkingOptions } = this.data;
    if (!current || checkingOptions || current.issue || (mode !== 'pickup' && delivery.closed(this))) return;
    this.setData({ checkingOptions: true });
    try {
      const { data } = await api.get('/catalog?merchantId=' + encodeURIComponent(this.optionMerchant), { auth: false });
      if (this.data.optionSheet !== current) return;
      const merchant = data.merchants.find(m => m.id === this.optionMerchant);
      const product = merchant?.products.find(p => p.id === current.product.id);
      if (!delivery.canOrder(this, merchant) || !product) throw new Error('门店暂停接单或餐品已下架');
      const items = cart.read(null, mode);
      const row = this.editingLine && findRow(items, { key: this.editingLine.lineKey, id: product.id });
      if (this.editingLine && (!row || row.quantity !== current.quantity)) throw new Error('购物车已变化，请重新打开');
      const checked = options.review({ priceCents: current.priceCents, choices: current.choices }, product, 0);
      const boxChanged = mode !== 'pickup' && (product.boxFeeCents || 0) !== (current.product.boxFeeCents || 0);
      if (checked.issue || checked.priceChange || boxChanged) {
        const valid = availableSelections(product, current.choices);
        this.setData({ optionSheet: sheet(product, valid, row) });
        throw new Error(checked.issue || checked.priceChange || '餐盒费已调整，请重新确认');
      }
      if (cart.count(items, product.id) + (row ? 0 : 1) > Math.min(99, product.availableStock)) {
        throw new Error('库存不足或超过 99 份，请先减量');
      }
      cart.add(items, product, merchant, current.quantity, mode, current.choices, row);
      this.setData({ optionSheet: null });
      if (this.data.merchant) this.setData({ 'merchant.products': merchant.products });
      else this.merchants.set(merchant.id, merchant);
      this.refreshCart();
    } catch (error) {
      if (this.data.optionSheet) this.setData({ 'optionSheet.warning': error.message });
    } finally {
      this.setData({ checkingOptions: false });
    }
  },
  changeLine(event) {
    const data = event.currentTarget.dataset;
    const mode = this.data.fulfillmentType;
    const items = cart.read(null, mode);
    const row = findRow(items, data);
    if (!row) return;
    const merchant = store(this, row);
    const product = merchant?.products.find(item => item.id === row.productId);
    const delta = data.remove ? -row.quantity : Number(data.delta);
    if (delta > 0 && (!delivery.canOrder(this, merchant) || !product)) return;
    cart.change(items, row, delta, product, mode);
    this.refreshCart();
    this.getTabBar?.()?.refresh?.();
  }
};
module.exports = { actions, picker, sheet };
