<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi, type OptionGroup } from '../api/admin'
import { money } from '../domain/rules'

const props = defineProps<{
  merchantId: string
  productId?: string
  groups?: OptionGroup[]
  base: number
}>()
type Source = { id: string; name: string; optionGroups: OptionGroup[] }
let serial = 0
function draft(groups: OptionGroup[], copy = false) {
  return groups.map(g => ({
    ...g, key: ++serial, options: g.options.map(o => ({
      ...o, key: ++serial, id: copy ? '' : o.id, extra: (o.extraCents / 100).toFixed(2)
    }))
  }))
}
type Group = ReturnType<typeof draft>[number]
const groups = ref<Group[]>([])
const sources = ref<Source[]>([])
const sourceId = ref('')
const copying = ref(false)
const loading = ref(false)
const source = computed(() => sources.value.find(row => row.id === sourceId.value))
const preview = ref(false)
const selected = ref<number[]>([])
watch(() => [props.merchantId, props.productId, props.groups], () => {
  groups.value = draft(props.groups || [])
  copying.value = false
  preview.value = false
  sourceId.value = ''
  sources.value = []
}, { immediate: true })

function blank(preferred: boolean) {
  return { id: '', key: ++serial, preferred, name: '', soldOut: false, extraCents: 0, extra: '0' }
}
function add(multiple: boolean) {
  groups.value.push({ name: '', multiple, key: ++serial, options: [blank(!multiple)] })
  groups.value.sort((a, b) => Number(a.multiple) - Number(b.multiple))
}
function move<T>(list: T[], index: number, step: number) {
  const target = index + step
  if (list[target]) list.splice(target, 0, ...list.splice(index, 1))
}
async function removeGroup(group: Group) {
  if (await ElMessageBox.confirm('保存后，已加购该组的顾客需要重新选择。', '删除分组？').catch(() => false)) {
    groups.value = groups.value.filter(g => g.key !== group.key)
  }
}
function removeOption(group: Group, index: number) {
  const [removed] = group.options.splice(index, 1)
  if (removed.preferred) {
    const next = group.options.find(o => !o.soldOut) || group.options[0]
    next.preferred = true
    ElMessage.info('已更新默认项')
  }
}
async function listSources() {
  const merchantId = props.merchantId
  if (!merchantId || loading.value) return
  loading.value = true
  try {
    const all: Source[] = []
    for (let page = 1; ; page++) {
      const data = await adminApi.products({ merchantId, page, pageSize: 100 })
      if (props.merchantId !== merchantId) return
      all.push(...data.rows as unknown as Source[])
      if (!data.rows.length || all.length >= data.total) break
    }
    sources.value = all.filter(row => row.id !== props.productId && row.optionGroups?.length)
    sourceId.value = ''
    copying.value = true
  } catch { ElMessage.error('无法加载本店其他餐品') }
  finally { loading.value = false }
}
async function copy() {
  const current = source.value
  if (!current) return
  if (await ElMessageBox.confirm('将替换当前规格与增加项，基础售价和库存保持不变。保存商品后生效。', '复制' + current.name).catch(() => false)) {
    groups.value = draft(current.optionGroups, true)
    copying.value = false
  }
}

function read(): OptionGroup[] {
  const used = new Set<string>()
  return groups.value.map((g, i) => {
    const name = g.name.trim()
    if (!name || used.has(name)) throw new Error('第 ' + (i + 1) + ' 组名称为空或重复')
    used.add(name)
    const labels = new Set<string>()
    return { name, multiple: g.multiple, options: g.options.map((o, j) => {
      const title = o.name.trim()
      if (!title || labels.has(title)) throw new Error(name + '第 ' + (j + 1) + ' 项名称为空或重复')
      labels.add(title)
      if (!/^\d+(\.\d{1,2})?$/.test(o.extra.trim()) || Number(o.extra) > 100000) {
        throw new Error(title + ' 加价须为 0 至 100000 元，最多两位小数')
      }
      return { id: o.id, name: title, extraCents: Math.round(Number(o.extra) * 100), preferred: o.preferred, soldOut: o.soldOut }
    }) }
  })
}
defineExpose({ read })
function showPreview() {
  try {
    read()
    selected.value = groups.value.filter(g => !g.multiple).flatMap(g => {
      const live = g.options.filter(o => !o.soldOut)
      const item = live.find(o => o.preferred) || live[0]
      return item ? [item.key] : []
    })
    preview.value = true
  } catch (error) { ElMessage.warning((error as Error).message) }
}
function choose(g: Group, key: number) {
  if (g.multiple && selected.value.includes(key)) selected.value = selected.value.filter(id => id !== key)
  else {
    if (!g.multiple) selected.value = selected.value.filter(id => !g.options.some(o => o.key === id))
    selected.value.push(key)
  }
}
const previewPrice = computed(() => {
  let min = props.base, total = props.base, varies = false
  for (const g of groups.value) {
    const prices = g.options.filter(o => !o.soldOut).map(o => Math.round(Number(o.extra) * 100))
    if (g.multiple) prices.push(0)
    if (!prices.length) return '已售罄'
    min += Math.min(...prices)
    varies ||= Math.max(...prices) > Math.min(...prices)
    for (const o of g.options) if (selected.value.includes(o.key)) total += Math.round(Number(o.extra) * 100)
  }
  return '菜单 ' + money(min) + (varies ? ' 起' : '') + '　已选 ' + money(total)
})
</script>

<template>
  <section class="product-options">
    <div class="op-row">
      <strong>规格与增加项</strong>
      <el-button link type="primary" :loading="loading" :disabled="!merchantId" @click="listSources">从本店复制</el-button>
      <el-button link type="primary" :disabled="!base" @click="showPreview">预览</el-button>
    </div>
    <p>各组选项加价叠加，免费填 0。所有组合共用总库存。</p>
    <div v-if="copying" class="op-group">
      <el-select v-model="sourceId" filterable placeholder="搜索本店其他餐品" no-data-text="暂无可复制的配置">
        <el-option v-for="row in sources" :key="row.id" :value="row.id" :label="row.name" />
      </el-select>
      <p v-for="g in source?.optionGroups" :key="g.name">{{ g.name }} · {{ g.multiple ? '多选' : '单选' }}
        <span v-for="o in g.options" :key="o.id">　{{ o.name }} +{{ money(o.extraCents) }} {{ o.preferred ? '默认' : '' }} {{ o.soldOut ? '售罄' : '' }}</span>
      </p>
      <div class="op-row"><el-button @click="copying = false">取消</el-button><el-button :disabled="!source" @click="copy">复制并替换</el-button></div>
    </div>
    <div v-for="(g, i) in groups" :key="g.key" class="op-group">
      <div class="op-row">
        <strong>{{ g.multiple ? '增加项 · 多选' : '规格 · 必选' }}</strong>
        <el-input v-model="g.name" class="op-name" aria-label="分组名称" placeholder="组名，如口味" />
        <el-button link :disabled="groups[i-1]?.multiple !== g.multiple" @click="move(groups,i,-1)">上移</el-button>
        <el-button link :disabled="groups[i+1]?.multiple !== g.multiple" @click="move(groups,i,1)">下移</el-button>
        <el-button link type="danger" @click="removeGroup(g)">删组</el-button>
      </div>
      <div v-for="(o, j) in g.options" :key="o.key" class="op-row op-item">
        <el-input v-model="o.name" class="op-name" aria-label="选项名称" placeholder="选项名称" />
        <el-input v-model="o.extra" class="op-extra" aria-label="加价（元）"><template #prefix>+ ¥</template></el-input>
        <el-button v-if="!g.multiple" link :type="o.preferred ? 'primary' : 'info'" @click="g.options.forEach(item => item.preferred = item.key === o.key)">{{ o.preferred ? '● 默认' : '设默认' }}</el-button>
        <el-switch v-model="o.soldOut" inline-prompt active-text="售罄" inactive-text="在售" aria-label="售罄状态" />
        <el-button link :disabled="!j" @click="move(g.options,j,-1)">上移</el-button>
        <el-button link :disabled="j + 1 === g.options.length" @click="move(g.options,j,1)">下移</el-button>
        <el-button link type="danger" :disabled="g.options.length === 1" @click="removeOption(g,j)">删除</el-button>
      </div>
      <el-button link type="primary" @click="g.options.push(blank(false))">＋ 添加选项</el-button>
    </div>
    <div class="op-row"><el-button plain @click="add(false)">＋ 规格组</el-button><el-button plain @click="add(true)">＋ 增加项组</el-button></div>
    <el-dialog v-model="preview" append-to-body title="点餐预览" width="min(460px, 94vw)">
      <div v-for="(g, i) in groups" :key="g.key" class="op-preview">
        <strong>{{ g.name }} · {{ g.multiple ? '可选多选' : '必选单选' }}</strong>
        <div class="op-row">
          <el-button v-for="o in g.options" :key="o.key" :type="selected.includes(o.key) ? 'primary' : 'default'" :disabled="o.soldOut" @click="choose(g,o.key)">
            {{ o.name }} {{ o.soldOut ? '售罄' : !i && !g.multiple ? money(base + Math.round(Number(o.extra)*100)) : Number(o.extra) ? '+' + money(Math.round(Number(o.extra)*100)) : '' }}
          </el-button>
        </div>
      </div>
      <strong>{{ previewPrice }}</strong>
    </el-dialog>
  </section>
</template>

<style scoped>
.product-options { margin: 0 0 20px; border-top: 1px solid var(--el-border-color-lighter); padding-top: 14px; }
.product-options p { font-size: 13px; line-height: 1.6; color: var(--el-text-color-regular); overflow-wrap: anywhere; }
.op-group { padding: 12px; background: var(--el-fill-color-light); border-radius: 10px; margin: 12px 0; }
.op-row { display: flex; align-items: center; gap: 9px; flex-wrap: wrap; margin: 8px 0; }
.op-row .el-button { margin: 0; }
.op-name { flex: 1; min-width: 105px; }
.op-extra { width: 100px; }
.op-item { padding: 5px 0; }
.op-preview { margin-bottom: 20px; }
.op-preview .el-button { max-width: 100%; white-space: normal; height: auto; min-height: 34px; overflow-wrap: anywhere; }
</style>
