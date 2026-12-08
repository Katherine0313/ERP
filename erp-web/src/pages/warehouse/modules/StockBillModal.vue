<template>
  <a-modal
      :visible="visible"
      :title="(billId ? '编辑' : '新增') + billLabel"
      width="1280px"
      :footer="null"
      :mask-closable="false"
      @cancel="close"
  >
    <!-- 表头 -->
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-row :gutter="16">
        <a-col v-if="typeOptions.length > 1" :span="4">
          <a-form-item label="单据类型" name="billType">
            <a-select v-model:value="form.billType" :options="typeOptions" @change="onBillTypeChange" />
          </a-form-item>
        </a-col>
        <a-col :span="5">
          <a-form-item label="业务日期" name="bizDate">
            <a-date-picker
                v-model:value="form.bizDate"
                show-time
                format="YYYY-MM-DD HH:mm:ss"
                style="width: 100%"
            />
          </a-form-item>
        </a-col>
        <a-col :span="5">
          <a-form-item :label="isTransfer ? '调出仓' : '仓库'" name="depotId">
            <a-select v-model:value="form.depotId" :options="depotOptions" placeholder="请选择仓库"
                      show-search option-filter-prop="label" @change="onDepotChange" />
          </a-form-item>
        </a-col>
        <a-col v-if="isTransfer" :span="5">
          <a-form-item label="调入仓" name="toDepotId">
            <a-select v-model:value="form.toDepotId" :options="otherDepotOptions" placeholder="请选择调入仓"
                      show-search option-filter-prop="label" />
          </a-form-item>
        </a-col>
        <a-col v-if="isSalesOut" :span="5">
          <a-form-item label="来源销售订单" name="sourceOrderId">
            <a-select v-model:value="form.sourceOrderId" :options="sourceOrderOptions" placeholder="请选择已审核订单"
                      show-search option-filter-prop="label" @change="onSourceOrderChange" />
          </a-form-item>
        </a-col>
        <a-col :span="5">
          <a-form-item :label="partnerLabel">
            <a-input v-model:value="form.partnerName" :maxlength="128" placeholder="选填" />
          </a-form-item>
        </a-col>
        <a-col :span="5">
          <a-form-item label="备注">
            <a-input v-model:value="form.remark" :maxlength="255" placeholder="整单备注" />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>

    <!-- 商品搜索 / 扫码 -->
    <div class="search-bar">
      <span class="search-label">商品</span>
      <a-select
          v-model:value="skuSelected"
          show-search
          :filter-option="false"
          :options="skuSelectOptions"
          :loading="skuSearching"
          placeholder="输入商品名称 / 编码 / 条码，回车扫码加购"
          style="width: 420px"
          @search="onSkuSearch"
          @change="onSkuSelect"
          @keydown.enter="onSkuEnter"
      />
      <span class="search-tip">支持扫码枪回车加购；同一商品同一单位再次加购自动合并数量</span>
      <a-button v-if="isCheck" :disabled="!form.depotId" @click="generateCheckSnapshot">
        生成盘点单
      </a-button>
    </div>
    <div v-if="isCheck" class="check-tip">盘点账面数量取自所选仓库当前结存；审核时以实时结存为准。</div>

    <!-- 明细 -->
    <a-table
        :columns="columns"
        :data-source="rows"
        :pagination="false"
        row-key="key"
        size="small"
        bordered
        :scroll="{ x: 1200 }"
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
              :options="record.units.map(unit => ({ value: unit.unitId, label: unit.unitName }))"
              placeholder="单位"
              style="width: 100%"
              @change="(value) => onUnitChange(record, value)"
          />
        </template>

        <template v-else-if="column.key === 'qty'">
          <a-input-number
              v-model:value="record.qty"
              :min="0.0001"
              :precision="4"
              style="width: 100%"
          />
        </template>

        <template v-else-if="column.key === 'price'">
          <a-input-number
              v-model:value="record.price"
              :min="0"
              :precision="2"
              style="width: 100%"
          />
        </template>

        <template v-else-if="column.key === 'amount'">
          {{ formatAmount(rowAmount(record)) }}
        </template>

        <template v-else-if="column.key === 'stock'">
          <span v-if="record.stockQty === null || record.stockQty === undefined">-</span>
          <span v-else :class="{ 'stock-short': stockShort(record) }">
            {{ formatQuantity(record.stockQty) }}
            <span v-if="stockShort(record)">（不足）</span>
          </span>
        </template>

        <template v-else-if="column.key === 'bookQty'">
          {{ formatQuantity(record.bookQty) }}
        </template>

        <template v-else-if="column.key === 'actualQty'">
          <a-input-number
              v-model:value="record.qty"
              :min="0"
              :precision="4"
              style="width: 100%"
          />
        </template>

        <template v-else-if="column.key === 'diffQty'">
          <span :class="{ 'stock-short': Number(record.qty || 0) < Number(record.bookQty || 0) }">
            {{ formatQuantity(checkDiff(record)) }}
          </span>
        </template>

        <template v-else-if="column.key === 'remark'">
          <a-input v-model:value="record.remark" :maxlength="255" placeholder="行备注" />
        </template>

        <template v-else-if="column.key === 'action'">
          <a-button type="link" size="small" danger @click="removeRow(index)">删除</a-button>
        </template>
      </template>
    </a-table>

    <!-- 合计 -->
    <div class="totals">
      <div class="total-item">
        <span class="total-label">总数量（基本单位）</span>
        <span class="total-value">{{ formatQuantity(totals.totalQty) }}</span>
      </div>
      <div class="total-item">
        <span class="total-label">总金额</span>
        <span class="total-value strong">{{ formatAmount(totals.totalAmount) }}</span>
      </div>
    </div>

    <!-- 底部按钮 -->
    <div class="footer-actions">
      <a-space>
        <a-button @click="close">取消</a-button>
        <a-button :loading="submitting && submitMode === 'draft'" :disabled="submitting" @click="onSubmit(false)">
          保存草稿
        </a-button>
        <a-button
            type="primary"
            :loading="submitting && submitMode === 'audit'"
            :disabled="submitting"
            @click="onSubmit(true)"
        >
          保存并审核
        </a-button>
      </a-space>
    </div>
  </a-modal>
</template>

<script setup>
import { computed, onBeforeUnmount, reactive, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { message } from 'ant-design-vue'
import {
  addStockBill,
  auditStockBill,
  getSkuStock,
  getStockBill,
  listDepotOptions,
  searchStockSku,
  updateStockBill,
} from '@/api/warehouse/bill.js'
import { warehouseCheckSnapshot } from '@/api/warehouse/stock.js'
import { getSaleOrder, pageSaleOrder } from '@/api/sale/order.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  billId: { type: [Number, String], default: null },
  billType: { type: String, default: 'PURCHASE_IN' },
  typeOptions: { type: Array, default: () => [] },
  billLabel: { type: String, default: '单据' },
  initialSourceId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const submitMode = ref('draft')
const depotOptions = ref([])

// ---------------- 表头 ----------------
const form = reactive({
  billType: props.billType,
  bizDate: null,
  depotId: undefined,
  toDepotId: undefined,
  sourceOrderId: undefined,
  sourceNo: '',
  partnerName: '',
  remark: '',
})

const isTransfer = computed(() => form.billType === 'TRANSFER')
const isCheck = computed(() => form.billType === 'CHECK')
const isSalesOut = computed(() => form.billType === 'SALES_OUT')
const isOutbound = computed(() => ['OTHER_OUT', 'TRANSFER', 'SALES_OUT', 'CHECK'].includes(form.billType))

const partnerLabel = computed(() => {
  if (form.billType === 'OTHER_OUT') return '领用部门/客户'
  if (form.billType === 'PURCHASE_IN') return '供应商'
  if (isSalesOut.value) return '客户'
  return '对方单位'
})

const otherDepotOptions = computed(() =>
    depotOptions.value.filter(item => item.value !== form.depotId)
)

const sourceOrderOptions = ref([])

const formRules = {
  billType: [{ required: true, message: '请选择单据类型', trigger: 'change' }],
  bizDate: [{ required: true, message: '请选择业务日期', trigger: 'change' }],
  depotId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  toDepotId: [{ required: true, message: '请选择调入仓', trigger: 'change' }],
  sourceOrderId: [{ required: true, message: '请选择来源销售订单', trigger: 'change' }],
}

// ---------------- 明细行 ----------------
const rows = ref([])
let rowSeq = 0

const nextKey = () => {
  rowSeq += 1
  return `row_${rowSeq}`
}

const columns = computed(() => {
  const list = [
    { title: '商品', key: 'product', width: 240 },
    { title: '规格', key: 'spec', width: 150 },
    { title: '单位', key: 'unit', width: 110 },
  ]
  if (isCheck.value) {
    list.push(
      { title: '账面数量', key: 'bookQty', width: 120, align: 'right' },
      { title: '实盘数量', key: 'actualQty', width: 130, align: 'right' },
      { title: '盈亏', key: 'diffQty', width: 110, align: 'right' },
    )
  } else {
    list.push(
      { title: '数量', key: 'qty', width: 120, align: 'right' },
      { title: '单价', key: 'price', width: 130, align: 'right' },
      { title: '金额', key: 'amount', width: 120, align: 'right' },
    )
  }
  if (isOutbound.value) {
    list.push({ title: '当前库存', key: 'stock', width: 110, align: 'right' })
  }
  list.push({ title: '备注', key: 'remark', width: 150 })
  list.push({ title: '操作', key: 'action', width: 70, align: 'center' })
  return list
})

const checkDiff = (row) => round4(rowBaseQty(row) - Number(row.bookQty || 0))

const round2 = (value) => {
  return Math.round(Number(value || 0) * 100) / 100
}

const round4 = (value) => {
  return Math.round(Number(value || 0) * 1e4) / 1e4
}

const rowAmount = (row) => {
  return round2(Number(row.qty || 0) * Number(row.price || 0))
}

const rowBaseQty = (row) => {
  return round4(Number(row.qty || 0) * Number(row.ratio || 1))
}

const stockShort = (row) => {
  return row.stockQty !== null && row.stockQty !== undefined
      && rowBaseQty(row) > Number(row.stockQty)
}

const totals = computed(() => {
  let totalQty = 0
  let totalAmount = 0
  for (const row of rows.value) {
    totalQty += rowBaseQty(row)
    totalAmount += rowAmount(row)
  }
  return { totalQty: round4(totalQty), totalAmount: round2(totalAmount) }
})

// ---------------- SKU 搜索 ----------------
const skuOptions = ref([])
const skuSearching = ref(false)
const skuKeyword = ref('')
const skuSelected = ref(undefined)
let searchTimer = null

const skuSelectOptions = computed(() =>
    skuOptions.value.map(item => ({
      value: item.skuId,
      label: `${item.productName}${item.specText ? ' / ' + item.specText : ''}（${item.skuCode}）`,
    }))
)

const onSkuSearch = (value) => {
  skuKeyword.value = value || ''
  if (searchTimer) {
    clearTimeout(searchTimer)
  }
  if (!skuKeyword.value.trim()) {
    skuOptions.value = []
    return
  }
  searchTimer = setTimeout(() => {
    skuSearching.value = true
    searchStockSku(skuKeyword.value.trim())
        .then(res => {
          skuOptions.value = res.data.data || []
        })
        .catch(err => {
          console.log('SKU 搜索失败', err)
        })
        .finally(() => {
          skuSearching.value = false
        })
  }, 300)
}

const onSkuEnter = () => {
  const keyword = skuKeyword.value.trim()
  if (!keyword) return
  // 已有候选项时交给 Select 自己回车选中，避免重复加购
  if (skuOptions.value.length > 0) return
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
      .catch(err => {
        console.log('SKU 搜索失败', err)
      })
      .finally(() => {
        skuSearching.value = false
      })
}

const onSkuSelect = (skuId) => {
  const option = skuOptions.value.find(item => item.skuId === skuId)
  if (!option) {
    return
  }
  addSku(option)
  skuKeyword.value = ''
  skuOptions.value = []
  skuSelected.value = undefined
}

const toUnits = (option, fallback) => {
  const units = (option && option.units ? option.units : []).map(unit => ({
    unitId: unit.unitId,
    unitName: unit.unitName,
    ratio: Number(unit.ratio || 1),
  }))
  if (units.length > 0) {
    return units
  }
  return [fallback]
}

const addSku = (option) => {
  const units = toUnits(option, {
    unitId: option.unitId,
    unitName: option.unitName,
    ratio: Number(option.ratio || 1),
  })
  const defaultUnit = units.find(unit => unit.unitId === option.unitId) || units[0]
  const existing = rows.value.find(row => row.skuId === option.skuId && row.unitId === defaultUnit.unitId)
  if (existing) {
    existing.qty = round4(Number(existing.qty || 0) + 1)
    return
  }
  const row = {
    key: nextKey(),
    skuId: option.skuId,
    productId: option.productId,
    productName: option.productName,
    skuCode: option.skuCode,
    barCode: option.barCode,
    specText: option.specText,
    units,
    unitId: defaultUnit.unitId,
    unitName: defaultUnit.unitName,
    ratio: Number(defaultUnit.ratio || 1),
    qty: 1,
    price: 0,
    stockQty: null,
    remark: '',
  }
  rows.value.push(row)
  refreshRowStock(row)
}

const onUnitChange = (row, unitId) => {
  const unit = row.units.find(item => item.unitId === unitId)
  row.unitName = unit ? unit.unitName : ''
  row.ratio = unit ? Number(unit.ratio || 1) : 1
}

const removeRow = (index) => {
  rows.value.splice(index, 1)
}

// ---------------- 库存 ----------------
const refreshRowStock = (row) => {
  if ((!isOutbound.value && !isCheck.value) || !form.depotId || !row.skuId) {
    row.stockQty = null
    return
  }
  getSkuStock(row.skuId, form.depotId)
      .then(res => {
        const qty = res.data.data && res.data.data.qty !== null
            ? Number(res.data.data.qty) : null
        row.stockQty = qty
        if (isCheck.value) {
          row.bookQty = qty
        }
      })
      .catch(() => {
        row.stockQty = null
      })
}

const refreshAllStock = () => {
  rows.value.forEach(refreshRowStock)
}

const onDepotChange = () => {
  refreshAllStock()
}

const onBillTypeChange = () => {
  refreshAllStock()
}

// ---------------- 打开 / 回填 ----------------
const newRequestId = () => {
  if (window.crypto && typeof window.crypto.randomUUID === 'function') {
    return window.crypto.randomUUID()
  }
  return `${Date.now()}-${Math.random().toString(16).slice(2)}`
}

let clientRequestId = ''

const resetForm = () => {
  Object.assign(form, {
    billType: props.billType,
    bizDate: dayjs(),
    depotId: undefined,
    toDepotId: undefined,
    sourceOrderId: undefined,
    sourceNo: '',
    partnerName: '',
    remark: '',
  })
  rows.value = []
  skuOptions.value = []
  skuKeyword.value = ''
  skuSelected.value = undefined
  clientRequestId = newRequestId()
  formRef.value?.clearValidate()
}

const loadDepotOptions = () => {
  return listDepotOptions({ enabled: true })
      .then(res => {
        const list = res.data.data || []
        depotOptions.value = list.map(item => ({
          value: item.id,
          label: item.depotName,
        }))
        if (!form.depotId && list.length > 0) {
          const defaultDepot = list.find(item => item.isDefault) || list[0]
          form.depotId = defaultDepot.id
        }
      })
      .catch(err => {
        console.log('仓库下拉加载失败', err)
      })
}

const findSkuOption = (skuCode) => {
  if (!skuCode) return Promise.resolve(null)
  return searchStockSku(skuCode)
      .then(res => {
        const list = res.data.data || []
        return list.find(item => item.skuCode === skuCode) || null
      })
      .catch(() => null)
}

const loadSourceOrderOptions = () => {
  return pageSaleOrder({ status: '1', pageNum: 1, pageSize: 200 })
      .then(res => {
        sourceOrderOptions.value = (res.data.data.records || []).map(order => ({
          value: order.id,
          label: `${order.orderNo}（${order.customerName || '-'}）`,
        }))
      })
      .catch(err => {
        console.log('销售订单下拉加载失败', err)
      })
}

const buildRowFromSku = (option, qty, extra = {}) => {
  const units = toUnits(option, {
    unitId: option.unitId,
    unitName: option.unitName,
    ratio: Number(option.ratio || 1),
  })
  const defaultUnit = units.find(unit => unit.unitId === option.unitId) || units[0]
  return {
    key: nextKey(),
    skuId: option.skuId,
    productId: option.productId,
    productName: option.productName,
    skuCode: option.skuCode,
    barCode: option.barCode,
    specText: option.specText,
    units,
    unitId: defaultUnit.unitId,
    unitName: defaultUnit.unitName,
    ratio: Number(defaultUnit.ratio || 1),
    qty: round4(qty),
    price: 0,
    stockQty: null,
    bookQty: null,
    remark: '',
    ...extra,
  }
}

const generateCheckSnapshot = () => {
  warehouseCheckSnapshot({ depotId: form.depotId })
      .then(res => Promise.all((res.data.data || []).map(snapshot =>
          findSkuOption(snapshot.skuCode).then(option => ({ snapshot, option }))
      )))
      .then(pairs => {
        rows.value = pairs
            .filter(({ option }) => !!option)
            .map(({ snapshot, option }) => buildRowFromSku(option, snapshot.qty, {
              bookQty: Number(snapshot.qty || 0),
              stockQty: Number(snapshot.qty || 0),
            }))
        message.success(`已生成 ${rows.value.length} 行盘点明细`)
      })
      .catch(err => {
        console.log('盘点快照生成失败', err)
      })
}

const applySourceOrder = (id) => {
  if (!id) {
    rows.value = []
    return Promise.resolve()
  }
  return getSaleOrder(id)
      .then(res => {
        const detail = res.data.data
        form.sourceNo = detail.orderNo || ''
        return Promise.all((detail.items || []).map(item =>
            findSkuOption(item.skuCode).then(option => ({ item, option }))
        ))
      })
      .then(pairs => {
        rows.value = pairs
            .filter(({ option }) => !!option)
            .map(({ item, option }) => {
              const remaining = Math.max(0,
                  Number(item.baseQty || item.qty || 0) - Number(item.outBaseQty || 0))
              const qty = remaining / Number(option.ratio || 1)
              return buildRowFromSku(option, qty, { price: Number(item.price || 0) })
            })
            .filter(row => row.qty > 0)
      })
      .catch(err => {
        console.log('销售订单明细加载失败', err)
      })
}

const onSourceOrderChange = (id) => {
  applySourceOrder(id)
}

const loadDetail = (id) => {
  return getStockBill(id)
      .then(res => {
        const data = res.data.data
        Object.assign(form, {
          billType: data.billType || props.billType,
          bizDate: data.bizDate ? dayjs(data.bizDate) : null,
          depotId: data.depotId || undefined,
          toDepotId: data.toDepotId || undefined,
          sourceOrderId: data.sourceId || undefined,
          sourceNo: data.sourceNo || '',
          partnerName: data.partnerName || '',
          remark: data.remark || '',
        })
        return Promise.all((data.items || []).map(item =>
            findSkuOption(item.skuCode).then(option => ({ item, option }))
        ))
      })
      .then(pairs => {
        rows.value = pairs.map(({ item, option }) => {
          const fallback = {
            unitId: item.unitId,
            unitName: item.unitName,
            ratio: Number(item.ratio || 1),
          }
          const units = toUnits(option, fallback)
          return {
            key: nextKey(),
            skuId: item.skuId,
            productId: item.productId,
            productName: item.productName || (option ? option.productName : ''),
            skuCode: item.skuCode,
            barCode: item.barCode,
            specText: item.specText || (option ? option.specText : ''),
            units,
            unitId: item.unitId,
            unitName: item.unitName,
            ratio: Number(item.ratio || 1),
            qty: Number(isCheck.value ? (item.actualQty || 0) : (item.qty || 1)),
            price: Number(item.price || 0),
            stockQty: null,
            bookQty: item.bookQty == null ? null : Number(item.bookQty),
            remark: item.remark || '',
          }
        })
        formRef.value?.clearValidate()
        refreshAllStock()
      })
      .catch(err => {
        console.log('库存单据详情加载失败', err)
      })
}

// 弹窗打开时：重置表单 → 加载仓库 → 回填详情
watch(() => props.visible, visible => {
  if (!visible) return
  resetForm()
  const extra = isSalesOut.value ? loadSourceOrderOptions() : Promise.resolve()
  Promise.all([loadDepotOptions(), extra])
      .then(() => {
        if (props.billId) return loadDetail(props.billId)
        if (isSalesOut.value && props.initialSourceId) {
          form.sourceOrderId = Number(props.initialSourceId)
          return applySourceOrder(form.sourceOrderId)
        }
        return null
      })
      .catch(err => {
        console.log('库存单据弹窗数据加载失败', err)
      })
})

onBeforeUnmount(() => {
  if (searchTimer) {
    clearTimeout(searchTimer)
  }
})

// ---------------- 提交 ----------------
const close = () => {
  emit('update:visible', false)
}

const validate = () => {
  if (isTransfer.value && (!form.toDepotId || form.toDepotId === form.depotId)) {
    message.warning('请选择与调出仓不同的调入仓')
    return false
  }
  if (isSalesOut.value && !form.sourceOrderId) {
    message.warning('请选择来源销售订单')
    return false
  }
  if (rows.value.length === 0) {
    message.warning('请至少添加一件商品')
    return false
  }
  for (let i = 0; i < rows.value.length; i++) {
    const row = rows.value[i]
    const line = i + 1
    if (!row.unitId) {
      message.warning(`第 ${line} 行请选择单位`)
      return false
    }
    if (isCheck.value) {
      if (Number(row.qty) < 0) {
        message.warning(`第 ${line} 行实盘数量不能为负`)
        return false
      }
      continue
    }
    if (!(Number(row.qty) > 0)) {
      message.warning(`第 ${line} 行数量必须大于 0`)
      return false
    }
    if (row.price === null || row.price === undefined || row.price === ''
        || Number(row.price) < 0) {
      message.warning(`第 ${line} 行单价不能为空`)
      return false
    }
  }
  return true
}

const onSubmit = (auditImmediately) => {
  formRef.value.validate()
      .then(() => {
        if (!validate()) return null
        submitMode.value = auditImmediately ? 'audit' : 'draft'
        const payload = {
          billType: form.billType,
          bizDate: form.bizDate.format('YYYY-MM-DDTHH:mm:ss'),
          depotId: form.depotId,
          partnerName: form.partnerName.trim() || null,
          remark: form.remark || '',
          clientRequestId,
          auditImmediately,
          items: rows.value.map(row => ({
            skuId: row.skuId,
            unitId: row.unitId,
            qty: Number(row.qty),
            price: isCheck.value ? 0 : Number(row.price),
            actualQty: isCheck.value ? Number(row.qty) : undefined,
            remark: row.remark || '',
          })),
        }
        if (isTransfer.value) {
          payload.toDepotId = form.toDepotId
        }
        if (isSalesOut.value) {
          payload.sourceType = 'SALES_ORDER'
          payload.sourceId = Number(form.sourceOrderId)
          payload.sourceNo = form.sourceNo
        }
        return payload
      })
      .then(payload => {
        if (!payload) return
        submitting.value = true
        if (!props.billId) {
          return addStockBill(payload).then(() => {
            message.success(auditImmediately ? '保存并审核成功' : '保存成功')
          })
        }
        return updateStockBill(props.billId, payload)
            .then(() => (auditImmediately ? auditStockBill(props.billId) : null))
            .then(() => {
              message.success(auditImmediately ? '保存并审核成功' : '保存成功')
            })
      })
      .then(() => {
        if (!submitting.value) return
        emit('saved')
        close()
      })
      .catch(err => {
        // 表单校验失败不弹提示；接口错误已由请求拦截器提示，这里只兜底网络异常
        if (err && err.errorFields) return
        if (!err || !err.response) {
          message.error('保存失败')
        }
        console.log('库存单据保存失败', err)
      })
      .finally(() => {
        submitting.value = false
      })
}
</script>

<style scoped>
.search-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 4px 0 12px;
}

.search-label {
  font-weight: 500;
}

.search-tip {
  color: #999;
  font-size: 12px;
}

.check-tip {
  color: #fa8c16;
  font-size: 12px;
  margin-bottom: 8px;
}

.product-name {
  font-weight: 500;
}

.product-code {
  color: #999;
  font-size: 12px;
}

.stock-short {
  color: #cf1322;
}

.totals {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px 32px;
  margin-top: 16px;
  padding: 12px 16px;
  background: #fafafa;
  border-radius: 4px;
}

.total-item {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.total-label {
  color: #666;
}

.total-value {
  font-weight: 500;
}

.total-value.strong {
  color: #cf1322;
  font-size: 16px;
}

.footer-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
