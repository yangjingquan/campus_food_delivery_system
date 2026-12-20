const { money } = require('./display');

function menu(product) {
  const groups = product.optionGroups || [];
  let min = product.priceCents;
  let varies = false;
  for (const group of groups) {
    const prices = group.options.filter(o => !o.soldOut).map(o => o.extraCents);
    if (group.multiple) prices.push(0);
    if (!prices.length) return { soldOut: true, priceText: '已售罄', configurable: true };
    min += Math.min(...prices);
    if (Math.max(...prices) > Math.min(...prices)) varies = true;
  }
  return { priceText: money(min) + (varies ? ' 起' : ''), configurable: !!groups.length, soldOut: false };
}

function defaults(product) {
  return (product.optionGroups || []).filter(group => !group.multiple).map(group => {
    const live = group.options.filter(o => !o.soldOut);
    return (live.find(o => o.preferred) || live[0])?.id;
  }).filter(Boolean);
}

function toggle(groups, selected, id) {
  const group = groups.find(g => g.options.some(o => o.id === id && !o.soldOut));
  if (!group) return selected;
  if (group.multiple) return selected.includes(id) ? selected.filter(x => x !== id) : [...selected, id];
  return [...selected.filter(x => !group.options.some(o => o.id === x)), id];
}

function identity(choices = []) {
  return choices.map(item => item.id).sort().join('/');
}

function summary(choices = []) {
  return choices.map(item => item.group + '：' + item.name + (item.extraCents ? ' +' + money(item.extraCents) : '')).join(' · ');
}

// 仅新增时使用默认值。编辑已有组合时，失效项必须由顾客重新选择。
function quote(product, selected) {
  const choices = [];
  let priceCents = product.priceCents;
  let issue = '';
  const groups = (product.optionGroups || []).map((group, index) => {
    const options = group.options.map(o => {
      const active = selected.includes(o.id) && !o.soldOut;
      if (active) {
        choices.push({ id: o.id, name: o.name, group: group.name, extraCents: o.extraCents });
        priceCents += o.extraCents;
      } else if (selected.includes(o.id)) issue = o.name + '已售罄，请重选';
      const label = !index && !group.multiple ? money(product.priceCents + o.extraCents)
        : o.extraCents ? '+' + money(o.extraCents) : '';
      return { ...o, active, label };
    });
    if (!issue && !group.multiple && options.filter(o => o.active).length !== 1) issue = '请选择' + group.name;
    return { ...group, options };
  });
  if (!issue && choices.length !== selected.length) issue = '选项已变更，请重选';
  return { groups, choices, priceCents, issue, optionText: summary(choices) };
}

function review(item, product, total) {
  const previous = item.choices || [];
  const next = product && quote(product, previous.map(c => c.id));
  let issue = product ? next.issue : '餐品已下架';
  const changed = previous.find(c => !next?.choices.some(n => n.id === c.id && n.name === c.name && n.group === c.group));
  if (!issue && changed) issue = changed.name + '已变更，请重选';
  const priceCents = issue ? item.priceCents : next.priceCents;
  const priceChange = !issue && (priceCents !== item.priceCents ||
    previous.some(c => next.choices.some(n => c.id === n.id && c.extraCents !== n.extraCents)));
  const cap = Math.min(product?.availableStock || 0, 99);
  if (!issue && total > cap) issue = '该餐品合计最多可买 ' + cap + ' 份';
  return {
    ...item, name: product?.name || item.name, photoPath: product?.photoPath || item.photoPath,
    choices: changed || !next || next.issue ? previous : next.choices,
    optionText: changed || !next || next.issue ? summary(previous) : next.optionText,
    priceChange: priceChange ? '价格已调整，原单价 ' + money(item.priceCents) + '，现 ' + money(priceCents) +
      (previous.length ? '。原选择 ' + summary(previous) : '') : '',
    boxFeeCents: product?.boxFeeCents || 0,
    boxFeeText: product?.boxFeeCents ? money(product.boxFeeCents) : '',
    priceCents, priceText: money(priceCents), amountText: money(priceCents * item.quantity),
    issue, unavailable: !!issue, canAdd: !issue && total < cap,
    hasQuote: Array.isArray(product?.optionGroups),
    configurable: !!(product && (product.optionGroups?.length || previous.length))
  };
}

module.exports = { menu, defaults, toggle, identity, summary, quote, review };
