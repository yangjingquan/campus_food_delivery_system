const test = require('node:test');
const assert = require('node:assert/strict');
global.wx = {
  getStorageSync(key) { return this.values?.[key] || []; },
  setStorageSync(key, value) { this.values = { ...(this.values || {}), [key]: value }; }
};
const cart = require('../utils/cart');

test('single merchant checkout charges one configured delivery fee', () => {
  const result = cart.totals([{ merchantId: 'M03', priceCents: 2000, quantity: 1 }], 400);
  assert.deepEqual(result, { foodCents: 2000, boxFeeCents: 0, deliveryFeeCents: 400, totalCents: 2400, merchantCount: 1 });
});

test('multiple merchants share payment and pay one fee per merchant', () => {
  const items = [
    { merchantId: 'M03', priceCents: 2000, quantity: 1 },
    { merchantId: 'M04', priceCents: 1600, quantity: 1 }
  ];
  assert.deepEqual(cart.totals(items, 400), { foodCents: 3600, boxFeeCents: 0, deliveryFeeCents: 800, totalCents: 4400, merchantCount: 2 });
  assert.equal(cart.groups(items).length, 2);
});

test('三家按首品顺序计费，同店多行不重复加收，支持免配送费和零加收', () => {
  const items = ['C', 'B', 'C', 'A'].map(merchantId => ({ merchantId, priceCents: 500, quantity: 2 }));
  const fee = id => ({ C: 300, B: 0, A: 500 })[id];
  const quote = cart.quoteGroups(cart.groups(items), fee, 'delivery', 100);
  assert.deepEqual([...quote.byMerchant.values()].map(row => row.deliveryFeeCents), [300, 100, 100]);
  assert.equal(quote.totals.deliveryFeeCents, 500);
  assert.equal(cart.totals(items.slice(1), fee, 'delivery', 100).deliveryFeeCents, 200);
  assert.equal(cart.totals(items, fee, 'delivery', 0).deliveryFeeCents, 300);
  assert.equal(cart.totals(items, fee, 'pickup', 100).deliveryFeeCents, 0);
});

test('quantity changes do not add another fee for the same merchant', () => {
  const result = cart.totals([{ merchantId: 'M03', priceCents: 2000, quantity: 2 }], 400);
  assert.equal(result.totalCents, 4400);
  assert.equal(result.deliveryFeeCents, 400);
});

test('adding the same product merges quantity and respects available stock', () => {
  const merchant = { id: 'M03', name: '巷口小碗饭' };
  const product = { id: 'P1', name: '香煎鸡腿饭', priceCents: 2000, availableStock: 2 };
  cart.save([]);
  cart.add(cart.read(), product, merchant, 1);
  const result = cart.add(cart.read(), product, merchant, 2);
  assert.equal(result.length, 1);
  assert.equal(result[0].quantity, 2);
});
