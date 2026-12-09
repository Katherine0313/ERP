<template>
  <div class="item-editor">
    <div class="item-toolbar">
      <span class="item-label">商品明细</span>
      <a-select
          v-model:value="skuSelected"
          show-search
          :filter-option="false"
          :options="skuOptions"
          :loading="skuSearching"
          placeholder="输入商品名称 / 编码 / 条码后回车加购"
          style="width: 420px"
          @search="onSkuSearch"
          @change="onSkuSelect"
          @keydown.enter="onSkuEnter"
      />
      <span class="item-tip">支持扫码枪回车加购；同一商品同一单位再次加购自动合并数量</span>
    </div>

    <a-table
        :columns="columns"
        :data-source="rows"
        :pagination="false"
        row-key="key"
        size="small"
        bordered
    >
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'product'">
          <div class="product-name">{{ record.productName }}</div>
          <div class="product-code">{{ record.skuCode }}</div>
        </template>
        <template v-else-if="column.key === 'spec'">
          {{ record.specText || '-' }}
        </template>
        <template v-else-if="column.key === 'unit'">
          <a-select
              v-model:value="record.unitId"
              :options="(record.units || []).map(unit => ({ value: unit.unitId, label: unit.unitName }))"
              placeholder="单位"
              style="width: 100%"
              @change="value => onUnitChange(record, value)"
          />
        </template>
        <template v-else-if="column.key === 'qty'">
          <a-input-number v-model:value="record.qty" :min="1" :precision="0" style="width: 100%" />
        </template>
        <template v-else-if="column.key === 'price'">
          <a-input-number v-model:value="record.price" :min="0" :precision="6" style="width: 100%" />
        </template>
        <template v-else-if="column.key === 'taxRate'">
          <a-input-number v-model:value="record.taxRate" :min="0" :max="100" :precision="4" style="width: 100%" />
        </template>
        <template v-else-if="column.key === 'amount'">
          {{ formatAmount(rowAmount(record)) }}
        </template>
        <template v-else-if="column.key === 'taxTotalAmount'">
          {{ formatAmount(rowTaxTotal(record)) }}
        </template>
        <template v-else-if="column.key === 'remark'">
          <a-input v-model:value="record.remark" :maxlength="255" placeholder="行备注" />
        </template>
        <template v-else-if="column.key === 'action'">
          <a-button type="link" size="small" danger @click="removeRow(index)">删除</a-button>
        </template>
      </template>
    </a-table>

    <div class="item-totals">
      <span>总数量（基本单位）：{{ formatQuantity(totals.totalBaseQty) }}</span>
      <span>不含税金额：{{ formatAmount(totals.totalAmount) }}</span>
      <span v-if="showTax">税额：{{ formatAmount(totals.taxAmount) }}</span>
      <span>价税合计：{{ formatAmount(totals.totalTaxAmount) }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { message } from 'ant-design-vue'
import { searchStockSku } from '@/api/warehouse/bill.js'
import { getPurchasePrice } from '@/api/purchase/order.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'

const props = defineProps({
  rows: { type: Array, default: () => [] },
  /** REQUISITION / ORDER / IN / RETURN */
  billType: { type: String, default: 'ORDER' },
  supplierId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:rows'])

const showTax = computed(() => props.billType !== 'REQUISITION')

const columns = computed(() => {
  const list = [
    { title: '商品', key: 'product' },
    { title: '规格', key: 'spec' },
    { title: '单位', key: 'unit' },
    { title: '数量', key: 'qty' },
    { title: '单价', key: 'price' },
  ]
  if (showTax.value) {
    list.push({ title: '税率(%)', key: 'taxRate' })
  }
  list.push({ title: '金额', key: 'amount' })
  if (showTax.value) {
    list.push({ title: '价税合计', key: 'taxTotalAmount' })
  }
  list.push({ title: '备注', key: 'remark' })
  list.push({ title: '操作', key: 'action' })
  return list
})

const round6 = value => Math.round(Number(value || 0) * 1e6) / 1e6
const rowAmount = row => round6(Number(row.qty || 0) * Number(row.price || 0))
const rowTaxAmount = row => {
  if (!showTax.value) return 0
  return round6(rowAmount(row) * Number(row.taxRate || 0) / 100)
}
const rowTaxTotal = row => round6(rowAmount(row) + rowTaxAmount(row))

const totals = computed(() => {
  let totalBaseQty = 0
  let totalAmount = 0
  let taxAmount = 0
  for (const row of props.rows) {
    totalBaseQty += Number(row.qty || 0) * Number(row.ratio || 1)
    totalAmount += rowAmount(row)
    taxAmount += rowTaxAmount(row)
  }
  return {
    totalBaseQty: Math.round(totalBaseQty),
    totalAmount: round6(totalAmount),
    taxAmount: round6(taxAmount),
    totalTaxAmount: round6(totalAmount + taxAmount),
  }
})

// ---------------- SKU 搜索 ----------------
const skuOptions = ref([])
const skuSearching = ref(false)
const skuKeyword = ref('')
const skuSelected = ref(undefined)
let searchTimer = null
let rowSeq = 0

const nextKey = () => {
  rowSeq += 1
  return `row_${rowSeq}`
}

const optionLabel = item =>
    `${item.productName}${item.specText ? ' / ' + item.specText : ''}（${item.skuCode}）`

const onSkuSearch = value => {
  skuKeyword.value = value || ''
  if (searchTimer) clearTimeout(searchTimer)
  if (!skuKeyword.value.trim()) {
    skuOptions.value = []
    return
  }
  searchTimer = setTimeout(() => {
    skuSearching.value = true
    searchStockSku(skuKeyword.value.trim())
        .then(res => {
          skuOptions.value = (res.data.data || []).map(item => ({
            value: item.skuId,
            label: optionLabel(item),
            raw: item,
          }))
        })
        .catch(err => console.log('SKU 搜索失败', err))
        .finally(() => {
          skuSearching.value = false
        })
  }, 300)
}

const onSkuEnter = () => {
  const keyword = skuKeyword.value.trim()
  if (!keyword || skuOptions.value.length > 0) return
  skuSearching.value = true
  searchStockSku(keyword)
      .then(res => {
        const list = res.data.data || []
        if (list.length === 0) {
          message.warning('未找到匹配商品，可尝试输入编码或条码')
          return
        }
        addSku(list[0])
        skuKeyword.value = ''
        skuOptions.value = []
        skuSelected.value = undefined
      })
      .catch(err => console.log('SKU 搜索失败', err))
      .finally(() => {
        skuSearching.value = false
      })
}

const onSkuSelect = skuId => {
  const option = skuOptions.value.find(item => item.value === skuId)
  if (!option) return
  addSku(option.raw)
  skuKeyword.value = ''
  skuOptions.value = []
  skuSelected.value = undefined
}

const toUnits = option => {
  const units = (option.units || []).map(unit => ({
    unitId: unit.unitId,
    unitName: unit.unitName,
    ratio: Number(unit.ratio || 1),
  }))
  if (units.length > 0) return units
  return [{ unitId: option.unitId, unitName: option.unitName, ratio: Number(option.ratio || 1) }]
}

const addSku = option => {
  const units = toUnits(option)
  const defaultUnit = units.find(unit => unit.unitId === option.unitId) || units[0]
  const existing = props.rows.find(row => row.skuId === option.skuId && row.unitId === defaultUnit.unitId)
  if (existing) {
    existing.qty = Number(existing.qty || 0) + 1
    return
  }
  const row = {
    key: nextKey(),
    skuId: option.skuId,
    productId: option.productId,
    productName: option.productName,
    skuCode: option.skuCode,
    specText: option.specText,
    units,
    unitId: defaultUnit.unitId,
    unitName: defaultUnit.unitName,
    ratio: Number(defaultUnit.ratio || 1),
    qty: 1,
    price: 0,
    taxRate: 0,
    includeTax: '0',
    remark: '',
    sourceItemId: null,
  }
  props.rows.push(row)
  refreshPrice(row)
  emit('update:rows', props.rows)
}

const onUnitChange = (row, unitId) => {
  const unit = (row.units || []).find(item => item.unitId === unitId)
  row.unitName = unit ? unit.unitName : ''
  row.ratio = unit ? Number(unit.ratio || 1) : 1
  refreshPrice(row)
}

const refreshPrice = row => {
  if (props.billType === 'REQUISITION' || !props.supplierId || !row.skuId) return
  getPurchasePrice({ supplierId: props.supplierId, skuId: row.skuId, unitId: row.unitId })
      .then(res => {
        const data = res.data.data || {}
        if (data.price !== null && data.price !== undefined) row.price = Number(data.price)
        if (data.taxRate !== null && data.taxRate !== undefined) row.taxRate = Number(data.taxRate)
        row.includeTax = data.includeTax || '0'
      })
      .catch(() => {})
}

const removeRow = index => {
  props.rows.splice(index, 1)
  emit('update:rows', props.rows)
}
</script>

<style scoped>
.item-editor {
  margin-top: 8px;
}

.item-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.item-label {
  font-weight: 500;
}

.item-tip {
  color: #999;
  font-size: 12px;
}

.product-name {
  font-weight: 500;
}

.product-code {
  color: #999;
  font-size: 12px;
}

.item-totals {
  display: flex;
  justify-content: flex-end;
  gap: 24px;
  margin-top: 12px;
  padding: 10px 16px;
  background: #fafafa;
  border-radius: 4px;
}
</style>
