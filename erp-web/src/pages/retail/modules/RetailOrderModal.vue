<script setup>
import { computed, onBeforeUnmount, reactive, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { message } from 'ant-design-vue'
import {
    addRetailOrder,
    auditRetailOrder,
    getRetailOrder,
    searchRetailSku,
    updateRetailOrder,
} from '@/api/retail/order.js'
import { listSaler } from '@/api/basic/saler.js'
import { RETAIL_PAY_METHOD } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import { getCurrentUser } from '@/utils/auth.js'

const props = defineProps({
    visible: { type: Boolean, default: false },
    orderId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const submitMode = ref('draft')
const salerOptions = ref([])

// 改价权限由登录 token 下发；没有权限时单价只读
const canModifyPrice = computed(() => !!getCurrentUser()?.canModifyPrice)

// ---------------- 表头 ----------------
const form = reactive({
    bizDate: null,
    salerId: undefined,
    payMethod: 'CASH',
    transactionNo: '',
    discountAmount: 0,
    paidAmount: 0,
    remark: '',
})

const formRules = {
    bizDate: [{ required: true, message: '请选择业务时间', trigger: 'change' }],
    salerId: [{ required: true, message: '请选择收银员', trigger: 'change' }],
}

const payMethodOptions = Object.keys(RETAIL_PAY_METHOD).map(value => ({
    value,
    label: RETAIL_PAY_METHOD[value],
}))

const isCash = computed(() => form.payMethod === 'CASH')
const needTransactionNo = computed(() => form.payMethod === 'WECHAT' || form.payMethod === 'ALIPAY')

const paidTouched = ref(false)

// ---------------- 明细行 ----------------
const rows = ref([])
let rowSeq = 0

function nextKey() {
    rowSeq += 1
    return `row_${rowSeq}`
}

const columns = [
    { title: '商品', key: 'product', width: 240 },
    { title: '规格', key: 'spec', width: 150 },
    { title: '单位', key: 'unit', width: 110 },
    { title: '数量', key: 'qty', width: 120, align: 'right' },
    { title: '单价', key: 'price', width: 130, align: 'right' },
    { title: '行优惠', key: 'discount', width: 130, align: 'right' },
    { title: '金额', key: 'amount', width: 120, align: 'right' },
    { title: '可用库存', key: 'stock', width: 110, align: 'right' },
    { title: '备注', key: 'remark', width: 150 },
    { title: '操作', key: 'action', width: 70, align: 'center' },
]

function round2(value) {
    return Math.round(Number(value || 0) * 100) / 100
}

function round4(value) {
    return Math.round(Number(value || 0) * 1e4) / 1e4
}

function rowGross(row) {
    return round2(Number(row.qty || 0) * Number(row.price || 0))
}

function rowAmount(row) {
    return Math.max(0, round2(rowGross(row) - Number(row.discountAmount || 0)))
}

function rowBaseQty(row) {
    return round4(Number(row.qty || 0) * Number(row.ratio || 1))
}

function stockShort(row) {
    return row.availableQty !== null && row.availableQty !== undefined
        && rowBaseQty(row) > Number(row.availableQty)
}

const totals = computed(() => {
    let totalQty = 0
    let itemsTotal = 0
    for (const row of rows.value) {
        totalQty += rowBaseQty(row)
        itemsTotal += rowAmount(row)
    }
    itemsTotal = round2(itemsTotal)
    const payable = Math.max(0, round2(itemsTotal - Number(form.discountAmount || 0)))
    const change = isCash.value
        ? Math.max(0, round2(Number(form.paidAmount || 0) - payable))
        : 0
    return { totalQty: round4(totalQty), itemsTotal, payable, change }
})

// 应收变化时同步实收：非现金固定全款；现金在用户未手工修改时跟随应收
watch(() => totals.value.payable, value => {
    if (!isCash.value || !paidTouched.value) {
        form.paidAmount = value
    }
})

function onPayMethodChange(value) {
    paidTouched.value = false
    form.paidAmount = totals.value.payable
    if (value === 'CASH') {
        form.transactionNo = ''
    }
}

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

function onSkuSearch(value) {
    skuKeyword.value = value || ''
    if (searchTimer) {
        clearTimeout(searchTimer)
    }
    if (!skuKeyword.value.trim()) {
        skuOptions.value = []
        return
    }
    searchTimer = setTimeout(async () => {
        skuSearching.value = true
        try {
            const res = await searchRetailSku(skuKeyword.value.trim())
            skuOptions.value = res.data.data || []
        } finally {
            skuSearching.value = false
        }
    }, 300)
}

async function onSkuEnter() {
    const keyword = skuKeyword.value.trim()
    if (!keyword) {
        return
    }
    // 已有候选项时交给 Select 自己回车选中，避免重复加购
    if (skuOptions.value.length > 0) {
        return
    }
    skuSearching.value = true
    try {
        const res = await searchRetailSku(keyword)
        const list = res.data.data || []
        if (list.length === 0) {
            message.warning('未找到匹配商品，可尝试输入编码或条码')
            return
        }
        addSku(list[0])
        skuKeyword.value = ''
        skuOptions.value = []
        skuSelected.value = undefined
    } finally {
        skuSearching.value = false
    }
}

function onSkuSelect(skuId) {
    const option = skuOptions.value.find(item => item.skuId === skuId)
    if (!option) {
        return
    }
    addSku(option)
    // 清空搜索，方便连续扫码/加购
    skuKeyword.value = ''
    skuOptions.value = []
    skuSelected.value = undefined
}

function addSku(option) {
    const unitId = option.unitId
    const existing = rows.value.find(row => row.skuId === option.skuId && row.unitId === unitId)
    if (existing) {
        existing.qty = round4(Number(existing.qty || 0) + 1)
        return
    }
    const units = (option.units || []).map(unit => ({
        unitId: unit.unitId,
        unitName: unit.unitName,
        ratio: Number(unit.ratio || 1),
        defaultFlag: unit.defaultFlag,
    }))
    if (units.length === 0) {
        units.push({ unitId, unitName: option.unitName, ratio: Number(option.ratio || 1) })
    }
    const unit = units.find(item => item.unitId === unitId) || units[0]
    const retailPrice = option.retailPrice === null || option.retailPrice === undefined
        ? null
        : Number(option.retailPrice)
    rows.value.push({
        key: nextKey(),
        skuId: option.skuId,
        productId: option.productId,
        productName: option.productName,
        skuCode: option.skuCode,
        barCode: option.barCode,
        specText: option.specText,
        units,
        unitId: unit.unitId,
        unitName: unit.unitName,
        ratio: Number(unit.ratio || 1),
        retailPrice,
        availableQty: option.availableQty === null || option.availableQty === undefined
            ? null
            : Number(option.availableQty),
        qty: 1,
        price: retailPrice === null ? null : round2(retailPrice * Number(unit.ratio || 1)),
        discountAmount: 0,
        remark: '',
    })
}

function onUnitChange(row, unitId) {
    const unit = row.units.find(item => item.unitId === unitId)
    row.unitName = unit ? unit.unitName : ''
    row.ratio = unit ? Number(unit.ratio || 1) : 1
    if (row.retailPrice !== null && row.retailPrice !== undefined) {
        row.price = round2(Number(row.retailPrice) * row.ratio)
    }
}

function removeRow(index) {
    rows.value.splice(index, 1)
}

// ---------------- 打开 / 回填 ----------------
function newRequestId() {
    if (window.crypto && typeof window.crypto.randomUUID === 'function') {
        return window.crypto.randomUUID()
    }
    return `${Date.now()}-${Math.random().toString(16).slice(2)}`
}

let clientRequestId = ''

function resetForm() {
    Object.assign(form, {
        bizDate: dayjs(),
        salerId: undefined,
        payMethod: 'CASH',
        transactionNo: '',
        discountAmount: 0,
        paidAmount: 0,
        remark: '',
    })
    rows.value = []
    skuOptions.value = []
    skuKeyword.value = ''
    skuSelected.value = undefined
    paidTouched.value = false
    clientRequestId = newRequestId()
    formRef.value?.clearValidate()
}

async function loadSalerOptions() {
    const res = await listSaler()
    salerOptions.value = res.data.data || []
}

async function findSkuOption(skuCode) {
    if (!skuCode) {
        return null
    }
    try {
        const res = await searchRetailSku(skuCode)
        const list = res.data.data || []
        return list.find(item => item.skuCode === skuCode) || null
    } catch (error) {
        return null
    }
}

async function loadDetail(id) {
    const res = await getRetailOrder(id)
    const data = res.data.data
    // 编辑时保留原实收，不随后续合计算出来的应收变动
    paidTouched.value = true
    Object.assign(form, {
        bizDate: data.bizDate ? dayjs(data.bizDate) : null,
        salerId: data.salerId,
        payMethod: data.payMethod || 'CASH',
        transactionNo: data.transactionNo || '',
        discountAmount: Number(data.discountAmount || 0),
        paidAmount: Number(data.paidAmount || 0),
        remark: data.remark || '',
    })
    const list = []
    for (const item of data.items || []) {
        const option = await findSkuOption(item.skuCode)
        const units = option && (option.units || []).length > 0
            ? option.units.map(unit => ({
                unitId: unit.unitId,
                unitName: unit.unitName,
                ratio: Number(unit.ratio || 1),
                defaultFlag: unit.defaultFlag,
            }))
            : [{ unitId: item.unitId, unitName: item.unitName, ratio: Number(item.ratio || 1) }]
        list.push({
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
            retailPrice: option && option.retailPrice !== null && option.retailPrice !== undefined
                ? Number(option.retailPrice)
                : null,
            availableQty: option && option.availableQty !== null && option.availableQty !== undefined
                ? Number(option.availableQty)
                : null,
            qty: Number(item.qty || 1),
            price: Number(item.price || 0),
            discountAmount: Number(item.discountAmount || 0),
            remark: item.remark || '',
        })
    }
    rows.value = list
    formRef.value?.clearValidate()
}

watch(() => props.visible, async visible => {
    if (!visible) {
        return
    }
    resetForm()
    await loadSalerOptions()
    if (props.orderId) {
        await loadDetail(props.orderId)
    }
})

onBeforeUnmount(() => {
    if (searchTimer) {
        clearTimeout(searchTimer)
    }
})

// ---------------- 提交 ----------------
function close() {
    emit('update:visible', false)
}

function validate() {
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
        if (!(Number(row.qty) > 0)) {
            message.warning(`第 ${line} 行数量必须大于 0`)
            return false
        }
        if (row.price === null || row.price === undefined || row.price === '' || Number(row.price) < 0) {
            message.warning(`第 ${line} 行单价不能为空`)
            return false
        }
        if (Number(row.discountAmount || 0) > rowGross(row)) {
            message.warning(`第 ${line} 行优惠不能超过行金额`)
            return false
        }
    }
    if (Number(form.discountAmount || 0) > totals.value.itemsTotal) {
        message.warning('整单优惠不能超过商品合计')
        return false
    }
    if (isCash.value && Number(form.paidAmount || 0) < totals.value.payable) {
        message.warning('实收金额不能小于应收金额')
        return false
    }
    if (needTransactionNo.value && !form.transactionNo.trim()) {
        message.warning('微信 / 支付宝收款必须填写第三方流水号')
        return false
    }
    return true
}

async function onSubmit(auditImmediately) {
    try {
        await formRef.value.validate()
    } catch (error) {
        return
    }
    if (!validate()) {
        return
    }
    submitMode.value = auditImmediately ? 'audit' : 'draft'
    const payload = {
        bizDate: form.bizDate.format('YYYY-MM-DDTHH:mm:ss'),
        salerId: form.salerId,
        payMethod: form.payMethod,
        transactionNo: form.transactionNo.trim() || null,
        discountAmount: Number(form.discountAmount || 0),
        // 非现金后端要求实收等于应收，直接不传，避免前端舍入误差导致校验失败
        paidAmount: isCash.value ? Number(form.paidAmount || 0) : null,
        remark: form.remark || '',
        clientRequestId,
        auditImmediately,
        items: rows.value.map(row => ({
            skuId: row.skuId,
            unitId: row.unitId,
            qty: Number(row.qty),
            price: Number(row.price),
            discountAmount: Number(row.discountAmount || 0),
            remark: row.remark || '',
        })),
    }
    submitting.value = true
    try {
        if (props.orderId) {
            await updateRetailOrder(props.orderId, payload)
            if (auditImmediately) {
                await auditRetailOrder(props.orderId)
                message.success('保存并审核成功')
            } else {
                message.success('保存成功')
            }
        } else {
            await addRetailOrder(payload)
            message.success(auditImmediately ? '保存并审核成功' : '保存成功')
        }
        emit('saved')
        close()
    } finally {
        submitting.value = false
    }
}
</script>

<template>
  <a-modal
      :visible="visible"
      :title="orderId ? '编辑零售单' : '零售开单'"
      width="1280px"
      :footer="null"
      :mask-closable="false"
      @cancel="close"
  >
    <!-- 表头 -->
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-row :gutter="16">
        <a-col :span="6">
          <a-form-item label="业务时间" name="bizDate">
            <a-date-picker
                v-model:value="form.bizDate"
                show-time
                format="YYYY-MM-DD HH:mm:ss"
                style="width: 100%"
            />
          </a-form-item>
        </a-col>
        <a-col :span="4">
          <a-form-item label="收银员" name="salerId">
            <a-select
                v-model:value="form.salerId"
                show-search
                option-filter-prop="label"
                :options="salerOptions.map(item => ({ value: item.id, label: item.name }))"
                placeholder="请选择收银员"
            />
          </a-form-item>
        </a-col>
        <a-col :span="4">
          <a-form-item label="收款方式">
            <a-select
                v-model:value="form.payMethod"
                :options="payMethodOptions"
                @change="onPayMethodChange"
            />
          </a-form-item>
        </a-col>
        <a-col v-if="needTransactionNo" :span="5">
          <a-form-item label="第三方流水号" required>
            <a-input v-model:value="form.transactionNo" :maxlength="64" placeholder="微信 / 支付宝流水号" />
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
    </div>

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
              :disabled="!canModifyPrice"
              style="width: 100%"
          />
        </template>

        <template v-else-if="column.key === 'discount'">
          <a-input-number
              v-model:value="record.discountAmount"
              :min="0"
              :precision="2"
              style="width: 100%"
          />
        </template>

        <template v-else-if="column.key === 'amount'">
          {{ formatAmount(rowAmount(record)) }}
        </template>

        <template v-else-if="column.key === 'stock'">
          <span v-if="record.availableQty === null || record.availableQty === undefined">-</span>
          <span v-else :class="{ 'stock-short': stockShort(record) }">
            {{ formatQuantity(record.availableQty) }}
            <span v-if="stockShort(record)">（不足）</span>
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

    <!-- 结算区 -->
    <div class="settlement">
      <div class="settlement-fields">
        <div class="settlement-item">
          <span class="settlement-label">整单优惠</span>
          <a-input-number
              v-model:value="form.discountAmount"
              :min="0"
              :precision="2"
              style="width: 130px"
          />
        </div>
        <div class="settlement-item">
          <span class="settlement-label">实收</span>
          <a-input-number
              v-model:value="form.paidAmount"
              :min="0"
              :precision="2"
              :disabled="!isCash"
              style="width: 130px"
              @change="paidTouched = true"
          />
        </div>
      </div>
      <div class="settlement-totals">
        <div class="total-item">
          <span class="total-label">件数</span>
          <span class="total-value">{{ formatQuantity(totals.totalQty) }}</span>
        </div>
        <div class="total-item">
          <span class="total-label">商品合计</span>
          <span class="total-value">{{ formatAmount(totals.itemsTotal) }}</span>
        </div>
        <div class="total-item">
          <span class="total-label">应收</span>
          <span class="total-value strong">{{ formatAmount(totals.payable) }}</span>
        </div>
        <div class="total-item">
          <span class="total-label">找零</span>
          <span class="total-value">{{ formatAmount(totals.change) }}</span>
        </div>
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

.settlement {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 16px;
  padding: 12px 16px;
  background: #fafafa;
  border-radius: 4px;
}

.settlement-fields {
  display: flex;
  flex-wrap: wrap;
  gap: 24px;
}

.settlement-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.settlement-label {
  color: #666;
}

.settlement-totals {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 28px;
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
