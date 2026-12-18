const api = require('../../utils/merchant/api');
const ui = require('./ui');
const options = require('../../utils/options');
const { sheet, picker } = require('../../utils/option-sheet');

let serial = 0;
function draft(groups = [], copy = false) {
  return groups.map(group => ({
    ...group, key: ++serial,
    options: group.options.map(o => ({
      ...o, key: ++serial, id: copy ? '' : o.id, extra: (o.extraCents / 100).toFixed(2)
    }))
  }));
}

function blank(preferred) {
  return { key: ++serial, id: '', name: '', extra: '0', soldOut: false, preferred };
}

function serialize(groups, preview = false) {
  const used = new Set();
  return groups.map((group, index) => {
    const name = group.name.trim();
    if (!name || used.has(name)) throw new Error('第 ' + (index + 1) + ' 组名称为空或重复');
    used.add(name);
    const labels = new Set();
    return {
      name, multiple: group.multiple,
      options: group.options.map((o, i) => {
        const title = o.name.trim();
        if (!title || labels.has(title)) throw new Error(name + '第 ' + (i + 1) + ' 项名称为空或重复');
        labels.add(title);
        let extraCents;
        try { extraCents = ui.cents(o.extra, true); }
        catch { throw new Error(title + ' 加价须为非负金额，最多两位小数'); }
        if (extraCents > 10000000) throw new Error(title + ' 加价不能超过 100000 元');
        return { id: preview ? String(o.key) : o.id, name: title, extraCents, preferred: o.preferred, soldOut: o.soldOut };
      })
    };
  });
}

function move(list, index, step) {
  const target = index + step;
  if (list[target]) [list[index], list[target]] = [list[target], list[index]];
}

const editor = {
  ...picker,
  addGroup(event) {
    const multiple = event.currentTarget.dataset.type === 'extra';
    const groups = [...this.data.groups, { key: ++serial, name: '', multiple, options: [blank(!multiple)] }];
    groups.sort((a, b) => Number(a.multiple) - Number(b.multiple));
    this.setData({ groups });
  },
  editField(event) {
    const { g, i, field } = event.currentTarget.dataset;
    const path = 'groups[' + g + ']' + (i == null ? '' : '.options[' + i + ']') + '.' + field;
    this.setData({ [path]: event.detail.value });
  },
  async editOptions(event) {
    const { action, step } = event.currentTarget.dataset;
    const g = Number(event.currentTarget.dataset.g);
    const i = Number(event.currentTarget.dataset.i);
    const groups = this.data.groups;
    const group = groups[g];
    const values = group.options;
    switch (action) {
      case 'group':
        if (groups[g + Number(step)]?.multiple === group.multiple) move(groups, g, Number(step));
        break;
      case 'delete':
        if (!await ui.confirm('删除分组', '保存后原有组合可能需要重新选择，确认删除该组？')) return;
        groups.splice(g, 1);
        break;
      case 'add': values.push(blank(false)); break;
      case 'move': move(values, i, Number(step)); break;
      case 'default': values.forEach((o, j) => { o.preferred = j === i; }); break;
      case 'sold': values[i].soldOut = !values[i].soldOut; break;
      case 'remove':
        if (values.length === 1) return;
        if (values.splice(i, 1)[0].preferred) {
          (values.find(o => !o.soldOut) || values[0]).preferred = true;
          wx.showToast({ title: '已更新默认项', icon: 'none' });
        }
        break;
    }
    this.setData({ groups });
  },
  previewOptions() {
    try {
      const product = {
        name: this.data.form.name || '餐品预览', picture: this.data.photo,
        priceCents: ui.cents(this.data.form.price), optionGroups: serialize(this.data.groups, true)
      };
      product.menuPrice = options.menu(product).priceText;
      this.setData({ optionSheet: sheet(product, options.defaults(product), null, true), formError: '' });
    } catch (error) { this.setData({ formError: error.message }); }
  },
  async loadSources() {
    try {
      const products = await api.request('/products');
      this.sources = products.filter(p => p.id !== this.id && p.optionGroups?.length);
      this.setData({ copying: true, keyword: '', sources: this.sources, source: null });
    } catch (error) { this.setData({ formError: error.message }); }
  },
  filterSources(event) {
    const keyword = event.detail.value.trim();
    this.setData({ sources: this.sources.filter(item => item.name.includes(keyword)), source: null });
  },
  showSource(event) {
    const item = this.data.sources[event.currentTarget.dataset.index];
    this.setData({ source: { name: item.name, groups: draft(item.optionGroups, true) } });
  },
  cancelCopy() { this.setData({ copying: false, source: null }); },
  async copyOptions() {
    const source = this.data.source;
    if (!source || !await ui.confirm('复制' + source.name, '将替换当前规格与增加项，基础售价和库存保持不变。保存商品后生效。')) return;
    this.setData({ groups: source.groups, copying: false, source: null });
  }
};
module.exports = { editor, serialize, draft };
