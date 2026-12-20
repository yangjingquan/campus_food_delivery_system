const options = require('./options');

// 两种取餐方式各用一份购物篮，首单自取不会带上已有外卖餐品。
function storageKey(mode) { return mode === 'pickup' ? 'pickupCart' : 'shoppingCart'; }
function read(merchantScope, mode) {
  const items = wx.getStorageSync(storageKey(mode)) || [];
  if (Array.isArray(merchantScope)) return items.filter(item => merchantScope.includes(item.merchantId));
  return merchantScope ? items.filter(item => item.merchantId === merchantScope) : items;
}
function save(items, mode) { wx.setStorageSync(storageKey(mode), items); return items; }
function totals(items, feeForMerchant, mode, additionalFeeCents) {
  return quoteGroups(groups(items), feeForMerchant, mode, additionalFeeCents).totals;
}

// 只传入参与结算的商户，明细和合计共用同一份报价。旧接口未返回加收费时沿用各店规则。
function quoteGroups(grouped, feeForMerchant, mode = 'delivery', additionalFeeCents) {
  const totals = { foodCents: 0, boxFeeCents: 0, deliveryFeeCents: 0, totalCents: 0, merchantCount: grouped.length };
  const byMerchant = new Map();
  grouped.forEach(({ merchantId, items }, index) => {
    const foodCents = items.reduce((sum, item) => sum + item.priceCents * item.quantity, 0);
    const boxFeeCents = mode === 'pickup' ? 0
      : items.reduce((sum, item) => sum + (item.boxFeeCents || 0) * item.quantity, 0);
    const additional = index > 0 && additionalFeeCents != null && mode !== 'pickup';
    let deliveryFeeCents = 0;
    if (additional) {
      deliveryFeeCents = additionalFeeCents;
    } else if (mode !== 'pickup') {
      const rule = typeof feeForMerchant === 'function' ? feeForMerchant(merchantId) : feeForMerchant;
      deliveryFeeCents = rule?.mode === 'PERCENTAGE'
        ? Math.floor((foodCents * rule.value + 5000) / 10000)
        : (rule?.value ?? rule ?? 0);
    }
    const totalCents = foodCents + boxFeeCents + deliveryFeeCents;
    byMerchant.set(merchantId, { foodCents, boxFeeCents, deliveryFeeCents, totalCents, additional });
    totals.foodCents += foodCents;
    totals.boxFeeCents += boxFeeCents;
    totals.deliveryFeeCents += deliveryFeeCents;
    totals.totalCents += totalCents;
  });
  return { totals, byMerchant };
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
  // 修改规格保留加入顺序，合并相同组合时保留两行中更早的位置。
  const editIndex = editing ? items.indexOf(editing) : items.length;
  const rest = items.filter(item => item !== editing);
  const current = rest.find(item => item.productId === product.id && item.merchantId === merchant.id
    && options.identity(item.choices) === options.identity(choices));
  const room = Math.min(99, product.availableStock) - count(rest, product.id);
  if (editing && room < delta) throw new Error('库存不足或超过 99 份，请先减量');
  if (current) {
    if (delta > 0 && options.review(current, product, count(rest, product.id)).issue) {
      throw new Error('已有组合失效，请先在购物车重选');
    }
    const currentIndex = rest.indexOf(current);
    if (editIndex >= 0 && editIndex < currentIndex) {
      rest.splice(currentIndex, 1);
      rest.splice(editIndex, 0, current);
    }
    return change(rest, current, delta, product, mode);
  }
  if (delta <= 0 || room <= 0) return items;
  const quote = options.quote(product, choices.map(c => c.id));
  if (quote.issue) throw new Error(quote.issue);
  rest.splice(editIndex < 0 ? rest.length : editIndex, 0, {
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
module.exports = { read, save, totals, quoteGroups, feeRule, add, groups, count, review, change };
