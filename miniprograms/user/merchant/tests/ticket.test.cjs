const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const source = fs.readFileSync(path.join(__dirname, '../pages/ticket/index.js'), 'utf8');

function pageFor(printing, extra = {}) {
  const calls = [];
  const printRequests = [];
  let definition;
  const response = {
    id: 'order-1', paidCents: 1500, deliveryCents: 200, code: 'pickup-token',
    lines: [{ name: '套餐', priceCents: 1300, quantity: 1, amountCents: 1300 }],
    ...extra
  };
  if (printing !== undefined) response.printing = printing;
  const api = { request: async (url, body, method) => {
    calls.push(url);
    if (url.endsWith('/ticket')) return response;
    if (url.endsWith('/print')) {
      printRequests.push({ body, method });
      return { status: 'waiting' };
    }
    if (url === '/profile') return { store: { name: '测试商户' } };
    if (url === '/orders/order-1') return { delivery: { building: '一号楼', room: '101' } };
    throw new Error('不应发起的请求 ' + url);
  } };
  vm.runInNewContext(source, {
    Page(value) { definition = value; },
    require(name) {
      if (name.endsWith('/page')) return { register(value) { definition = value; } };
      if (name.endsWith('/api')) return api;
      if (name.endsWith('/config')) return { apiEnvironment: 'development' };
      return {
        orderPath: id => '/orders/' + id,
        money: cents => '¥' + (cents / 100).toFixed(2),
        action: async (page, work) => work()
      };
    },
    wx: { setClipboardData({ data }) { calls.push(data); }, getStorageSync() { return ''; }, setStorageSync() {}, removeStorageSync() {}, showToast() {} },
    clearTimeout, setTimeout
  });
  const page = {
    ...definition, data: { ...definition.data },
    setData(values) { Object.assign(this.data, values); }
  };
  page.onLoad({ id: 'order-1' });
  return { page, calls, printRequests };
}

test('外卖小票单列餐盒费和配送费', async () => {
  const { page, calls } = pageFor(undefined, { boxFeeCents: 50, paidCents: 1550 });
  await page.refresh();
  page.copy();
  assert.match(calls.at(-1), /餐盒费 ¥0\.50\n配送费 ¥2\.00\n总金额 ¥15\.50/);
});

test('复制小票逐行保留同一餐品的不同规格、增加项和整单备注', async () => {
  const { page, calls } = pageFor(undefined, { remark: '不要香菜', tableware: '两份餐具', lines: [
    { name: '麻辣烫', optionText: '规格：经典 · 口味：微辣 · 炸串：菜卷(+¥2.00)', priceCents: 1600, quantity: 2, amountCents: 3200 },
    { name: '麻辣烫', optionText: '口味：清汤', priceCents: 1400, quantity: 1, amountCents: 1400 }
  ] });
  await page.refresh();
  page.copy();
  assert.match(calls.at(-1), /¥32\.00\n  规格：经典\n  口味：微辣\n  炸串：菜卷\(\+¥2\.00\)\n麻辣烫.*¥14\.00\n  口味：清汤/);
  assert.match(calls.at(-1), /餐具：两份餐具\n备注：不要香菜\n下单时间/);
  assert.equal(calls.at(-1).split('备注：').length, 2);
});

test('自取小票只显示有内容的备注和餐具要求', async () => {
  const { page, calls } = pageFor({ status: 'submitted' }, { fulfillmentType: 'pickup', remark: '   ' });
  await page.refresh();
  page.copy();
  assert.doesNotMatch(calls.at(-1), /备注：|餐具：/);
  assert.match(calls.at(-1), /到店自取/);
});

test('旧版接口缺少 printing 时可预览小票，并明确提示更新打印服务', async () => {
  const { page, calls } = pageFor(undefined);
  await page.refresh();
  assert.equal(page.data.error, '');
  assert.equal(page.data.loading, false);
  assert.equal(page.data.ticket.printing.status, 'unavailable');
  assert.equal(page.data.store.name, '测试商户');
  assert.equal(page.data.ticket.address, '一号楼 101');
  assert.equal(page.data.ticket.createdTime, '当前接口未提供');
  assert.equal(page.data.lines[0].unitPrice, '¥13.00');
  assert.equal(page.data.canPrint, false);
  assert.match(page.data.ticket.printing.message, /更新商户接口服务/);
  page.print();
  assert.equal(calls.some(url => url.endsWith('/print')), false);
});

test('空的或不完整的打印状态均可正常展示页面', async () => {
  for (const printing of [null, {}, { status: 'invalid' }]) {
    const { page } = pageFor(printing);
    await page.refresh();
    assert.equal(page.data.error, '');
    assert.equal(page.data.canPrint, false);
    assert.equal(page.data.ticket.printing.status, 'unavailable');
  }
});

test('新版接口保持真实状态和小票数据，不额外查询旧版元数据', async () => {
  const { page, calls } = pageFor({ status: 'submitted', message: '已提交', providerId: 'p-1' }, {
    merchantName: '商户 A', address: '二号楼 201', createdTime: '2026-11-19 19:00:00', orderQrImage: 'data:image/png;base64,example'
  });
  await page.refresh();
  assert.equal(page.data.canPrint, true);
  assert.equal(page.data.printPending, false);
  assert.equal(page.data.printLabel, '已提交打印');
  assert.equal(page.data.store.name, '商户 A');
  assert.equal(page.data.ticket.printing.providerId, 'p-1');
  assert.deepEqual(calls, ['/orders/order-1/ticket']);
});

test('新版接口没有历史打印任务时仍支持打印，排队时禁用重复提交', async () => {
  const { page, printRequests } = pageFor({ status: 'none', message: '尚无打印任务' });
  await page.refresh();
  assert.equal(page.data.canPrint, true);
  assert.equal(page.data.printPending, false);
  await page.print();
  assert.equal(printRequests.length, 1);
  assert.equal(printRequests[0].method, 'POST');
  assert.match(printRequests[0].body.requestKey, /^print_/);
  const pending = pageFor({ status: 'waiting', message: '已排队' });
  await pending.page.refresh();
  assert.equal(pending.page.data.canPrint, true);
  assert.equal(pending.page.data.printPending, true);
  pending.page.print();
  assert.equal(pending.calls.some(url => url.endsWith('/print')), false);
});
