const options = require('./options');

// 两种取餐方式各用一份购物篮，首单自取不会带上已有外卖餐品。
function storageKey(mode) { return mode === 'pickup' ? 'pickupCart' : 'shoppingCart'; }
function read(merchantScope, mode) {
  const items = wx.getStorageSync(storageKey(mode)) || [];
  if (Array.isArray(merchantScope)) return items.filter(item => merchantScope.includes(item.merchantId));
  return merchantScope ? items.filter(item => item.merchantId === merchantScope) : items;
}
function save(items, mode) { wx.setStorageSync(storageKey(mode), items); return items; }
function totals(items, feeForMerchant, mode = 'delivery') {
  let foodCents = 0;
  let boxFeeCents = 0;
  let deliveryFeeCents = 0;
  const grouped = groups(items);
  for (const group of grouped) {
    const subtotal = group.items.reduce((sum, item) => sum + item.priceCents * item.quantity, 0);
    foodCents += subtotal;
    if (mode === 'pickup') continue;
    // 每份餐品只收一次餐盒费，配送费仍按餐品小计计算。
    boxFeeCents += group.items.reduce((sum, item) => sum + (item.boxFeeCents || 0) * item.quantity, 0);
    const rule = typeof feeForMerchant === 'function' ? feeForMerchant(group.merchantId) : feeForMerchant;
    deliveryFeeCents += rule?.mode === 'PERCENTAGE'
      ? Math.floor((subtotal * rule.value + 5000) / 10000)
      : (rule?.value ?? rule ?? 0);
  }
  return {
    foodCents, boxFeeCents, deliveryFeeCents,
    totalCents: foodCents + boxFeeCents + deliveryFeeCents, merchantCount: grouped.length
  };
}
function feeRule(merchant, config) {
  return merchant?.deliveryFeeRule ?? merchant?.deliveryFeeCents ?? config?.deliveryFeeRule ?? config?.deliveryFeeCents ?? 0;
}
function count(items, id) {
  return items.reduce((n, item) => item.productId === id ? n + item.quantity : n, 0);
}

function review(items, products) {
  const catalog = new Map(products.map(p => [p.id, p]));
  return items.map(item => options.review(item, catalog.get(item.productId), count(items, item.productId)));
}

function change(items, row, delta, product, mode) {
  const remaining = Math.min(99, product?.availableStock || 0) - count(items, row.productId);
  const next = row.quantity + (delta > 0 ? Math.max(0, Math.min(delta, remaining)) : delta);
  return save(items.map(item => item === row ? { ...item, quantity: next } : item).filter(item => item.quantity > 0), mode);
}

function add(items, product, merchant, delta = 1, mode, choices = [], editing) {
  const rest = items.filter(item => item !== editing);
  const current = rest.find(item => item.productId === product.id && item.merchantId === merchant.id
    && options.identity(item.choices) === options.identity(choices));
  const room = Math.min(99, product.availableStock) - count(rest, product.id);
  if (editing && room < delta) throw new Error('库存不足或超过 99 份，请先减量');
  if (current) {
    if (delta > 0 && options.review(current, product, count(rest, product.id)).issue) {
      throw new Error('已有组合失效，请先在购物车重选');
    }
    return change(rest, current, delta, product, mode);
  }
  if (delta <= 0 || room <= 0) return items;
  const quote = options.quote(product, choices.map(c => c.id));
  if (quote.issue) throw new Error(quote.issue);
  rest.push({
    productId: product.id, merchantId: merchant.id, merchantName: merchant.name,
    name: product.name, description: product.description, priceCents: quote.priceCents,
    boxFeeCents: product.boxFeeCents || 0, choices: quote.choices,
    quantity: Math.min(room, delta), availableStock: product.availableStock,
    lineKey: editing?.lineKey && options.identity(editing.choices) === options.identity(choices)
      ? editing.lineKey : Date.now() + '_' + Math.random().toString(36).slice(2, 10),
    artwork: product.artwork, color: product.color, photoPath: product.photoPath
  });
  return save(rest, mode);
}
function groups(items) {
  const result = new Map();
  items.forEach(item => {
    if (!result.has(item.merchantId)) result.set(item.merchantId, { merchantId: item.merchantId, merchantName: item.merchantName, items: [] });
    result.get(item.merchantId).items.push(item);
  });
  return [...result.values()];
}
module.exports = { read, save, totals, feeRule, add, groups, count, review, change };
