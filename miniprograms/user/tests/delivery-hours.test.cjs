const test = require('node:test');
const assert = require('node:assert/strict');
const { status } = require('../utils/delivery-hours');

const config = { serviceStart: '10:30', serviceEnd: '20:30', paymentMode: 'mock' };
const beijing = time => Date.parse('2026-12-23T' + time + '+08:00');
const event = dataset => ({ currentTarget: { dataset } });

test('北京时间按后台时段开餐，截止时停止外卖，次日恢复', () => {
  assert.deepEqual(status(config, beijing('10:29:59')), { closed: true, delay: 1000 });
  assert.equal(status(config, beijing('10:30:00')).closed, false);
  assert.deepEqual(status(config, beijing('20:29:59')), { closed: false, delay: 1000 });
  assert.equal(status(config, beijing('20:30:00')).closed, true);
  assert.deepEqual(status(config, beijing('21:46:00')), { closed: true, delay: (12 * 60 + 44) * 60000 });
  assert.equal(status({ ...config, serviceEnd: '22:00' }, beijing('21:46:00')).closed, false);
  assert.equal(status({}, beijing('12:00:00')).closed, true);
});

test('跨过配送截止时间，外卖各入口停用且保留购物车，营业商户仍可自取', async t => {
  t.mock.timers.enable({ apis: ['Date', 'setTimeout'], now: beijing('20:29:59') });
  const product = { id: 'P1', name: '拌面', priceCents: 700, availableStock: 8 };
  const merchant = { id: 'M', name: '小店', open: true, products: [product] };
  const storage = { shoppingCart: [{ merchantId: 'M', productId: 'P1', quantity: 1, priceCents: 700 }] };
  const navigations = [];
  const submissions = [];
  global.wx = {
    getStorageSync: key => storage[key],
    setStorageSync(key, value) { storage[key] = value; },
    navigateTo({ url, complete }) { navigations.push(url); complete?.(); },
    showToast() {},
    request({ url, data, success }) {
      if (url.endsWith('/checkout')) submissions.push(data);
      const response = url.endsWith('/addresses')
        ? { rows: [{ id: 'A', latitude: 41.8, longitude: 123.4 }] }
        : { merchants: [merchant] };
      success({ statusCode: 200, data: response });
    }
  };
  global.getApp = () => ({ getConfig: async () => config, ensureLogin: async () => ({ id: 9 }) });
  async function loadPage(name, query = {}) {
    let definition;
    global.Page = page => { definition = page; };
    require('../pages/' + name + '/index');
    const page = {
      ...definition, data: { ...definition.data },
      setData(patch) { Object.assign(this.data, patch); }
    };
    page.onLoad?.(query);
    await page.load();
    assert.equal(page.data.loadError, '');
    t.after(() => page.onUnload());
    return page;
  }
  const home = await loadPage('home');
  const store = await loadPage('store', { id: 'M' });
  const cart = await loadPage('cart');
  const confirm = await loadPage('confirm', { merchantId: 'M' });
  assert.equal(home.data.deliveryClosed, false);
  assert.equal(store.data.canOrder, true);
  assert.equal(cart.data.checkoutCount, 1);
  assert.equal(confirm.data.unavailable, false);
  store.chooseOptions(event({ id: 'P1' }));
  assert.ok(store.data.optionSheet);

  t.mock.timers.tick(1000);
  assert.equal(home.data.deliveryClosed, true);
  assert.equal(home.data.merchants[0].open, true);
  assert.equal(store.data.optionSheet, null);
  assert.equal(store.data.canOrder, false);
  assert.equal(cart.data.checkoutCount, 0);
  assert.equal(confirm.data.deliveryClosed, true);
  const add = event({ id: 'P1', delta: 1 });
  store.change(add);
  store.changeLine(add);
  cart.change(add);
  store.checkout();
  cart.checkout();
  await confirm.submit();
  assert.equal(storage.shoppingCart[0].quantity, 1);
  assert.deepEqual(navigations, []);
  assert.deepEqual(submissions, []);

  store.chooseFulfillment(event({ mode: 'pickup' }));
  store.change(add);
  store.change(add);
  store.checkout();
  assert.equal(storage.pickupCart[0].quantity, 2);
  assert.match(navigations[0], /fulfillmentType=pickup/);
  store.chooseFulfillment(event({ mode: 'delivery' }));
  store.syncFromOtherMode();
  assert.equal(storage.shoppingCart[0].quantity, 1);
  assert.equal(store.data.canOrder, false);

  t.mock.timers.tick(14 * 3600000);
  assert.equal(home.data.deliveryClosed, false);
  assert.equal(store.data.canOrder, true);
  assert.equal(cart.data.checkoutCount, 1);
  assert.equal(confirm.data.deliveryClosed, false);
  merchant.open = false;
  await store.load();
  store.chooseFulfillment(event({ mode: 'pickup' }));
  store.change(add);
  assert.equal(store.data.canOrder, false);
  assert.equal(storage.pickupCart[0].quantity, 2);
});
