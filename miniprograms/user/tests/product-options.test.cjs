const test = require('node:test');
const assert = require('node:assert/strict');
const storage = {};
global.wx = {
  getStorageSync: key => storage[key],
  setStorageSync: (key, value) => { storage[key] = value; },
  removeStorageSync: key => { delete storage[key]; },
  navigateTo() {}
};
const options = require('../utils/options');
const cart = require('../utils/cart');
const editor = require('../merchant/utils/product-options');
const item = (id, name, extraCents = 0, preferred = false) => ({ id, name, extraCents, preferred, soldOut: false });
function menu() {
  return { id: 'P', name: '麻辣烫', priceCents: 1400, availableStock: 5, optionGroups: [
    { name: '规格', multiple: false, options: [item('a', '经典', 0, true), item('b', '全菜', 100)] },
    { name: '口味', multiple: false, options: [item('c', '清汤', 0, true), item('d', '微辣'), item('e', '特辣', 100)] },
    { name: '炸串', multiple: true, options: [item('f', '酥肉', 500), item('g', '菜卷', 200)] },
    { name: '饮品', multiple: true, options: [item('h', '可乐', 300)] }
  ] };
}

function page(path) {
  let definition;
  global.Page = value => { definition = value; };
  require(path);
  return { ...definition, data: { ...definition.data }, setData(patch) {
    for (const [key, value] of Object.entries(patch)) {
      const parts = key.split('.');
      const final = parts.pop();
      parts.reduce((obj, part) => obj[part], this.data)[final] = value;
    }
  } };
}
const event = dataset => ({ currentTarget: { dataset } });

test('单选互斥、多选可取消，叠加各维度和多个增加项组', () => {
  const product = menu();
  let selected = options.defaults(product);
  assert.equal(options.menu(product).priceText, '¥14.00 起');
  for (const [id, price] of [['a',1400], ['b',1500], ['d',1500], ['f',2000], ['g',2200], ['e',2300], ['h',2600], ['f',2100]]) {
    selected = options.toggle(product.optionGroups, selected, id);
    const quote = options.quote(product, selected);
    assert.equal(quote.issue, '');
    assert.equal(quote.priceCents, price);
  }
  assert.deepEqual(selected.sort(), ['b','e','g','h']);
});

test('默认售罄仅影响新选择，旧组合保留并失效，增加项售罄不阻挡主餐', () => {
  const product = menu();
  const previous = options.quote(product, options.defaults(product));
  product.optionGroups[0].options[0].soldOut = true;
  assert.deepEqual(options.defaults(product), ['b','c']);
  assert.equal(options.menu(product).priceText, '¥15.00 起');
  assert.match(options.review(previous, product, 1).issue, /经典已售罄/);
  assert.match(options.review(previous, undefined, 1).issue, /下架/);
  product.optionGroups[0].options[1].soldOut = true;
  assert.ok(options.menu(product).soldOut);
  product.optionGroups = product.optionGroups.slice(2);
  for (const group of product.optionGroups) group.options.forEach(o => { o.soldOut = true; });
  assert.equal(options.menu(product).priceText, '¥14.00');
  assert.equal(options.quote(product, []).issue, '');
  assert.ok(options.review(previous, product, 1).unavailable);
});

test('复制只继承配置，不沿用选项标识或来源基础价', () => {
  const original = menu();
  original.optionGroups[2].options[0].soldOut = true;
  const draft = editor.draft(original.optionGroups, true);
  assert.equal(editor.serialize(draft)[0].options[0].id, '');
  assert.equal(editor.serialize(draft)[2].options[0].soldOut, true);
  const copy = { priceCents: 1800, optionGroups: editor.serialize(draft, true) };
  assert.equal(options.quote(copy, options.defaults(copy)).groups[0].options[1].label, '¥19.00');
  draft[0].options[0].extra = '0.001';
  assert.throws(() => editor.serialize(draft), /两位小数/);
  assert.equal(original.optionGroups[0].options[0].extraCents, 0);
});

test('修改首品规格或合并重复组合后仍保留首家商户', () => {
  const p = menu();
  const first = options.quote(p, ['a','c']).choices;
  const second = options.quote(p, ['a','d']).choices;
  let rows = cart.add([], p, { id: 'M' }, 1, 'delivery', first);
  rows.push({ merchantId: 'N', productId: 'P2', quantity: 1 });
  rows = cart.add(rows, p, { id: 'M' }, 1, 'delivery', second, rows[0]);
  assert.equal(rows[0].merchantId, 'M');
  rows = cart.add(rows, p, { id: 'M' }, 1, 'delivery', first);
  rows = cart.add(rows, p, { id: 'M' }, 1, 'delivery', first, rows[0]);
  assert.deepEqual(rows.map(row => row.merchantId), ['M', 'N']);
  assert.equal(rows[0].quantity, 2);
});

test('同价换口味分行，重选后合并，数量和改价按组合校验', () => {
  const p = menu();
  const merchant = { id: 'M' };
  const first = options.quote(p, ['a','c']).choices;
  const second = options.quote(p, ['a','d']).choices;
  let rows = cart.add([], p, merchant, 3, 'pickup', first);
  rows = cart.add(rows, p, merchant, 3, 'pickup', second);
  assert.deepEqual(rows.map(r => r.quantity), [3,2]);
  rows = cart.add(rows, p, merchant, 2, 'pickup', first, rows[1]);
  assert.deepEqual(rows.map(r => r.quantity), [5]);
  p.priceCents = 1300;
  p.optionGroups[1].options[0].extraCents = 100;
  assert.ok(cart.review(rows, [p])[0].priceChange);
  p.optionGroups[1].options[0].name = '不辣';
  assert.ok(cart.review(rows, [p])[0].issue);
  assert.ok(cart.review([{ productId: 'P', quantity: 1, priceCents: 1400 }], [p])[0].issue);
});

test('店铺弹窗、结算和支付回写按组合保留新加份数与另一购物车', async () => {
  const product = menu();
  const merchant = { id: 'M', name: '餐厅', open: true, products: [product] };
  let sent;
  wx.request = ({ url, data, success }) => {
    if (url.endsWith('/checkout')) {
      sent = data;
      return success({ statusCode: 200, data: { payment: { id: 'paid', status: 'UNPAID' } } });
    }
    success({ statusCode: 200, data: { merchants: [merchant] } });
  };
  global.getApp = () => ({ getConfig: async () => ({ paymentMode: 'mock' }), ensureLogin: async () => ({ id: 8 }) });
  cart.save([], 'pickup');
  cart.save([{ productId: 'P', quantity: 9 }]);
  const store = page('../pages/store/index');
  store.onLoad({ scene: 'M' });
  await store.load();
  for (const ids of [['b','d','g','f'], ['f','g','b','d'], []]) {
    store.chooseOptions(event({ id: 'P' }));
    ids.forEach(id => store.selectOption(event({ id })));
    await store.saveOptions();
  }
  assert.equal(store.data.selectedFoodText, '¥58.00');
  assert.equal(store.data.selectedItems.length, 2);
  const confirm = page('../pages/confirm/index');
  confirm.onLoad({ merchantId: 'M', fulfillmentType: 'pickup' });
  await confirm.load();
  await confirm.submit();
  assert.equal(sent.expectedTotalCents, 5800);
  assert.equal(sent.items[0].expectedUnitCents, 2200);
  assert.equal(sent.items[0].choices.length, 4);
  const rows = cart.read(null, 'pickup');
  cart.change(rows, rows[0], 1, product, 'pickup');
  const payment = page('../pages/payment-result/index');
  payment.paymentId = 'paid';
  payment.removePaidItems(8);
  payment.removePaidItems(8);
  assert.deepEqual(cart.read(null, 'pickup').map(r => [r.quantity,r.priceCents]), [[1,2200]]);
  assert.equal(cart.read()[0].quantity, 9);
});
