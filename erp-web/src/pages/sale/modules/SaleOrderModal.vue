<template>
  <a-modal
      :visible="visible"
      :title="orderId ? '修改销售订单' : '新增销售订单'"
      width="1280px"
      :confirm-loading="submitting"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <!-- 表头 -->
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-row :gutter="16">
        <a-col :span="6">
          <a-form-item label="客户" name="customerId">
            <a-select
                v-model:value="form.customerId"
                show-search
                option-filter-prop="label"
                :options="customerSelectOptions"
                placeholder="请选择客户"
                @change="onCustomerChange"
            />
          </a-form-item>
        </a-col>
        <a-col :span="4">
          <a-form-item label="销售员" name="salerId">
            <a-select
                v-model:value="form.salerId"
                show-search
                option-filter-prop="label"
                :options="salerSelectOptions"
                placeholder="请选择销售员"
            />
          </a-form-item>
        </a-col>
        <a-col :span="5">
          <a-form-item label="业务日期" name="bizDate">
            <a-date-picker
                v-model:value="form.bizDate"
                style="width: 100%"
            />
          </a-form-item>
        </a-col>
        <a-col :span="4">
          <a-form-item label="收款方式" name="payType">
            <a-select
                v-model:value="form.payType"
                allow-clear
                placeholder="请选择"
                :options="payTypeOptions"
            />
          </a-form-item>
        </a-col>
        <a-col :span="5">
          <a-form-item label="优惠方式">
            <a-radio-group v-model:value="form.discountMode">
              <a-radio value="rate">按比例</a-radio>
              <a-radio value="amount">按金额</a-radio>
            </a-radio-group>
          </a-form-item>
        </a-col>

        <a-col :span="4">
          <a-form-item :label="form.discountMode === 'rate' ? '优惠率(%)' : '优惠金额'">
            <a-input-number
                v-if="form.discountMode === 'rate'"
                v-model:value="form.discountRate"
                :min="0"
                :max="100"
                :precision="4"
                style="width: 100%"
            />
            <a-input-number
                v-else
                v-model:value="form.discountAmount"
                :min="0"
                :precision="2"
                style="width: 100%"
            />
          </a-form-item>
        </a-col>
        <a-col :span="4">
          <a-form-item label="已收金额">
            <a-input-number v-model:value="form.receivedAmount" :min="0" :precision="2" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="4">
          <a-form-item label="订金">
            <a-input-number v-model:value="form.depositAmount" :min="0" :precision="2" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="备注" name="remark">
            <a-input v-model:value="form.remark" :maxlength="500" placeholder="订单备注" />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>

    <!-- 明细 -->
    <div class="detail-toolbar">
      <span class="detail-title">订单明细</span>
      <a-button type="primary" size="small" @click="addRow">添加明细</a-button>
    </div>

    <a-table
        :columns="columns"
        :data-source="rows"
        :pagination="false"
        row-key="key"
        size="small"
        bordered
        :scroll="{ x: 1250 }"
    >
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'product'">
          <a-select
              v-model:value="record.productId"
              show-search
              option-filter-prop="label"
              :options="productSelectOptions"
              :loading="record.loading"
              placeholder="选择商品"
              style="width: 100%"
              @change="onProductChange(record)"
          />
        </template>

        <template v-else-if="column.key === 'sku'">
          <a-select
              v-model:value="record.skuId"
              :options="record.skuOptions"
              :disabled="!record.productId || record.skuOptions.length <= 1"
              placeholder="规格"
              style="width: 100%"
              @change="onSkuChange(record)"
          />
        </template>

        <template v-else-if="column.key === 'unit'">
          <a-select
              v-model:value="record.unitId"
              :options="record.unitOptions"
              :disabled="!record.productId"
              placeholder="单位"
              style="width: 100%"
              @change="onUnitChange(record)"
          />
        </template>

        <template v-else-if="column.key === 'qty'">
          <a-input-number
              v-model:value="record.qty"
              :min="0"
              :precision="4"
              style="width: 100%"
          />
        </template>

        <template v-else-if="column.key === 'price'">
          <a-input-number
              v-model:value="record.price"
              :min="0"
              :precision="6"
              style="width: 100%"
              @change="(value) => onPriceChange(record, value)"
          />
        </template>

        <template v-else-if="column.key === 'taxRate'">
          <a-input-number
              v-model:value="record.taxRate"
              :min="0"
              :max="100"
              :precision="4"
              style="width: 100%"
          />
        </template>

        <template v-else-if="column.key === 'amount'">
          {{ formatAmount(rowAmount(record)) }}
        </template>

        <template v-else-if="column.key === 'taxAmount'">
          {{ formatAmount(rowTaxAmount(record)) }}
        </template>

        <template v-else-if="column.key === 'taxTotalAmount'">
          {{ formatAmount(rowTaxTotal(record)) }}
        </template>

        <template v-else-if="column.key === 'remark'">
          <a-input v-model:value="record.remark" :maxlength="500" placeholder="备注" />
        </template>

        <template v-else-if="column.key === 'action'">
          <a-button type="link" size="small" danger @click="removeRow(index)">删除</a-button>
        </template>
      </template>
    </a-table>

    <!-- 合计 -->
    <div class="totals">
      <div class="total-item">
        <span class="total-label">数量合计</span>
        <span class="total-value">{{ formatQuantity(totals.totalQty) }}</span>
      </div>
      <div class="total-item">
        <span class="total-label">不含税金额</span>
        <span class="total-value">{{ formatAmount(totals.totalAmount) }}</span>
      </div>
      <div class="total-item">
        <span class="total-label">税额</span>
        <span class="total-value">{{ formatAmount(totals.taxAmountSum) }}</span>
      </div>
      <div class="total-item">
        <span class="total-label">价税合计</span>
        <span class="total-value">{{ formatAmount(totals.totalTaxAmount) }}</span>
      </div>
      <div class="total-item">
        <span class="total-label">优惠</span>
        <span class="total-value">{{ formatAmount(totals.discountAmountOf) }}</span>
      </div>
      <div class="total-item">
        <span class="total-label">应收总额</span>
        <span class="total-value strong">{{ formatAmount(totals.finalAmount) }}</span>
      </div>
      <div class="total-item">
        <span class="total-label">已收 + 订金</span>
        <span class="total-value">
          {{ formatAmount(Number(form.receivedAmount || 0) + Number(form.depositAmount || 0)) }}
        </span>
      </div>
      <div class="total-item">
        <span class="total-label">本次欠款</span>
        <span class="total-value strong">{{ formatAmount(totals.debtAmount) }}</span>
      </div>
    </div>
  </a-modal>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { message } from 'ant-design-vue'
import { addSaleOrder, getSaleOrder, getSalePrice, updateSaleOrder } from '@/api/sale/order.js'
import { listCustomer } from '@/api/basic/customer.js'
import { listSaler } from '@/api/basic/saler.js'
import { getProduct, listProduct, listUnit } from '@/api/product/product.js'
import { PAY_TYPE } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'

const props = defineProps({
    visible: { type: Boolean, default: false },
    orderId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

// ---------------- 表单状态 ----------------
const formRef = ref()
const submitting = ref(false)

const customerOptions = ref([])
const salerOptions = ref([])
const productOptions = ref([])
const unitOptions = ref([])

const form = reactive({
    customerId: undefined,
    salerId: undefined,
    bizDate: null,
    payType: undefined,
    discountMode: 'rate',
    discountRate: 0,
    discountAmount: 0,
    receivedAmount: 0,
    depositAmount: 0,
    remark: '',
})

const formRules = {
    customerId: [{ required: true, message: '请选择客户', trigger: 'change' }],
    salerId: [{ required: true, message: '请选择销售员', trigger: 'change' }],
    bizDate: [{ required: true, message: '请选择业务日期', trigger: 'change' }],
}

const customerSelectOptions = computed(() =>
    customerOptions.value.map(item => ({
        value: item.id,
        label: item.customerNo ? `${item.name}（${item.customerNo}）` : item.name,
    }))
)

const salerSelectOptions = computed(() =>
    salerOptions.value.map(item => ({ value: item.id, label: item.name }))
)

const productSelectOptions = computed(() =>
    productOptions.value.map(item => ({
        value: item.id,
        label: item.productNo ? `${item.name}（${item.productNo}）` : item.name,
    }))
)

const payTypeOptions = Object.keys(PAY_TYPE).map(value => ({ value, label: PAY_TYPE[value] }))

// ---------------- 明细行 ----------------
const rows = ref([])
let rowSeq = 0

const nextKey = () => {
    rowSeq += 1
    return `row_${rowSeq}`
}

const newRow = () => {
    return {
        key: nextKey(),
        productId: undefined,
        skuId: undefined,
        unitId: undefined,
        skuOptions: [],
        unitOptions: [],
        skusRaw: [],
        baseUnitId: null,
        productName: '',
        unitName: '',
        qty: 1,
        price: null,
        taxRate: null,
        includeTax: '0',
        priceType: null,
        manualPrice: false,
        remark: '',
        loading: false,
    }
}

const columns = [
    { title: '商品', key: 'product', width: 220 },
    { title: '规格', key: 'sku', width: 170 },
    { title: '单位', key: 'unit', width: 120 },
    { title: '数量', key: 'qty', width: 110, align: 'right' },
    { title: '单价(不含税)', key: 'price', width: 140, align: 'right' },
    { title: '税率(%)', key: 'taxRate', width: 100, align: 'right' },
    { title: '金额', key: 'amount', width: 110, align: 'right' },
    { title: '税额', key: 'taxAmount', width: 100, align: 'right' },
    { title: '价税合计', key: 'taxTotalAmount', width: 110, align: 'right' },
    { title: '备注', key: 'remark', width: 150 },
    { title: '操作', key: 'action', width: 70, align: 'center' },
]

const addRow = () => {
    rows.value.push(newRow())
}

const removeRow = (index) => {
    rows.value.splice(index, 1)
}

// ---------------- 金额计算（与后端同口径，金额 6 位小数） ----------------
const round6 = (value) => {
    return Math.round(Number(value || 0) * 1e6) / 1e6
}

const rowAmount = (row) => {
    return round6(Number(row.price || 0) * Number(row.qty || 0))
}

const rowTaxAmount = (row) => {
    return round6(rowAmount(row) * Number(row.taxRate || 0) / 100)
}

const rowTaxTotal = (row) => {
    return round6(rowAmount(row) + rowTaxAmount(row))
}

const totals = computed(() => {
    let totalQty = 0
    let totalAmount = 0
    let taxAmountSum = 0
    let totalTaxAmount = 0
    for (const row of rows.value) {
        totalQty += Number(row.qty || 0)
        totalAmount += rowAmount(row)
        taxAmountSum += rowTaxAmount(row)
        totalTaxAmount += rowTaxTotal(row)
    }
    totalQty = round6(totalQty)
    totalAmount = round6(totalAmount)
    taxAmountSum = round6(taxAmountSum)
    totalTaxAmount = round6(totalTaxAmount)

    const discountAmountOf = form.discountMode === 'rate'
        ? round6(totalTaxAmount * Number(form.discountRate || 0) / 100)
        : round6(Number(form.discountAmount || 0))
    const finalAmount = round6(totalTaxAmount - discountAmountOf)
    const debtAmount = round6(finalAmount - Number(form.receivedAmount || 0) - Number(form.depositAmount || 0))
    return { totalQty, totalAmount, taxAmountSum, totalTaxAmount, discountAmountOf, finalAmount, debtAmount }
})

// ---------------- 下拉数据 ----------------
const loadOptions = () => {
    return Promise.all([listCustomer(), listSaler(), listProduct(), listUnit()])
        .then(([customerRes, salerRes, productRes, unitRes]) => {
            customerOptions.value = customerRes.data.data || []
            salerOptions.value = salerRes.data.data || []
            productOptions.value = productRes.data.data || []
            unitOptions.value = unitRes.data.data || []
        })
}

// ---------------- 商品 / SKU / 单位级联 ----------------
const skuLabel = (sku) => {
    const names = (sku.attributes || []).map(item => item.valueName).filter(Boolean)
    return names.length ? names.join(' / ') : '默认规格'
}

const fallbackUnits = (baseUnitId) => {
    if (!baseUnitId) {
        return []
    }
    const unit = unitOptions.value.find(item => item.id === baseUnitId)
    return [{ value: baseUnitId, label: unit ? unit.name : '基础单位' }]
}

const applySkuUnits = (row, sku, baseUnitId) => {
    const units = (sku && sku.units) || []
    if (units.length > 0) {
        row.unitOptions = units.map(item => ({ value: item.unitId, label: item.unitName }))
        const target = units.find(item => item.defaultFlag === '1') || units[0]
        row.unitId = target.unitId
        row.unitName = target.unitName
    } else {
        row.unitOptions = fallbackUnits(baseUnitId)
        row.unitId = baseUnitId || undefined
        const unit = unitOptions.value.find(item => item.id === baseUnitId)
        row.unitName = unit ? unit.name : ''
    }
}

const onProductChange = (row) => {
    row.skuId = undefined
    row.unitId = undefined
    row.price = null
    row.taxRate = null
    row.includeTax = '0'
    row.priceType = null
    row.manualPrice = false
    row.skuOptions = []
    row.unitOptions = []
    row.skusRaw = []
    row.productName = ''
    row.unitName = ''

    if (!row.productId) {
        return
    }
    const selected = productOptions.value.find(item => item.id === row.productId)
    row.productName = selected ? selected.name : ''

    row.loading = true
    getProduct(row.productId)
        .then(res => {
            const data = res.data.data
            const skus = (data.skus || []).filter(item => item.enabled !== false)
            row.skusRaw = skus
            row.baseUnitId = data.unitId
            row.skuOptions = skus.map(item => ({ value: item.id, label: skuLabel(item) }))

            if (skus.length === 0) {
                row.unitOptions = fallbackUnits(data.unitId)
                row.unitId = data.unitId || undefined
                message.warning('该商品未配置规格，无法自动取价，请手工填写单价')
                return null
            }
            const sku = skus.find(item => item.defaultFlag === '1') || skus[0]
            row.skuId = sku.id
            applySkuUnits(row, sku, data.unitId)
            return fetchPrice(row)
        })
        .catch(err => {
            console.log('商品详情加载失败', err)
        })
        .finally(() => {
            row.loading = false
        })
}

const onSkuChange = (row) => {
    const sku = row.skusRaw.find(item => item.id === row.skuId)
    applySkuUnits(row, sku, row.baseUnitId)
    row.manualPrice = false
    fetchPrice(row)
}

const onUnitChange = (row) => {
    row.manualPrice = false
    fetchPrice(row)
}

// ---------------- 取价 ----------------
// 取价：未配置价格时保留空单价，允许手工填写
const fetchPrice = (row) => {
    if (!form.customerId || !row.skuId) return Promise.resolve()
    row.loading = true
    return getSalePrice({
        customerId: form.customerId,
        skuId: row.skuId,
        unitId: row.unitId,
    })
        .then(res => {
            const data = res.data.data || {}
            if (data.price === null || data.price === undefined) {
                row.price = null
                message.warning('该商品暂未配置销售价格，请手工填写单价')
                return
            }
            row.price = Number(data.price)
            row.taxRate = data.taxRate === null || data.taxRate === undefined ? row.taxRate : Number(data.taxRate)
            row.includeTax = data.includeTax || '0'
            row.priceType = data.priceType || null
            row.manualPrice = false
        })
        .catch(() => {
            // 取价失败（如未配置价格）：拦截器已提示，保留空单价允许手工填写
            row.price = null
        })
        .finally(() => {
            row.loading = false
        })
}

const onCustomerChange = () => {
    const targets = rows.value.filter(row => row.productId && row.skuId && !row.manualPrice)
    Promise.all(targets.map(row => fetchPrice(row)))
}

const onPriceChange = (row, value) => {
    if (value === null || value === undefined || value === '') {
        row.manualPrice = false
        fetchPrice(row)
        return
    }
    row.manualPrice = true
}

// ---------------- 打开 / 回填 ----------------
const resetForm = () => {
    Object.assign(form, {
        customerId: undefined,
        salerId: undefined,
        bizDate: dayjs(),
        payType: undefined,
        discountMode: 'rate',
        discountRate: 0,
        discountAmount: 0,
        receivedAmount: 0,
        depositAmount: 0,
        remark: '',
    })
    rows.value = []
    formRef.value?.clearValidate()
}

// 编辑回填：按商品去重拉取详情，填充规格和单位下拉
const fillRowOptionsForEdit = () => {
    const productIds = [...new Set(rows.value.map(row => row.productId).filter(Boolean))]
    return Promise.all(productIds.map(id => getProduct(id).then(res => ({ id, data: res.data.data }))))
        .then(results => {
            const cache = new Map(results.map(item => [item.id, item.data]))
            for (const row of rows.value) {
                if (!row.productId) continue
                const data = cache.get(row.productId)
                if (!data) continue
                const skus = (data.skus || []).filter(item => item.enabled !== false)
                row.skusRaw = skus
                row.baseUnitId = data.unitId
                row.skuOptions = skus.map(item => ({ value: item.id, label: skuLabel(item) }))
                if (row.skuId && !row.skuOptions.some(item => item.value === row.skuId)) {
                    row.skuOptions.push({ value: row.skuId, label: row.specText || '原规格' })
                }

                const sku = skus.find(item => item.id === row.skuId)
                const units = (sku && sku.units) || []
                if (units.length > 0) {
                    row.unitOptions = units.map(item => ({ value: item.unitId, label: item.unitName }))
                } else {
                    row.unitOptions = fallbackUnits(data.unitId)
                }
                if (row.unitId && !row.unitOptions.some(item => item.value === row.unitId)) {
                    row.unitOptions.push({ value: row.unitId, label: row.unitName || '原单位' })
                }
                if (!row.unitId) {
                    row.unitId = row.unitOptions.length > 0 ? row.unitOptions[0].value : data.unitId
                }
            }
        })
}

const loadDetail = (id) => {
    return getSaleOrder(id)
        .then(res => {
            const data = res.data.data
            Object.assign(form, {
                customerId: data.customerId,
                salerId: data.salerId,
                bizDate: data.bizDate ? dayjs(data.bizDate) : null,
                payType: data.payType || undefined,
                discountMode: Number(data.discountAmount || 0) > 0 ? 'amount' : 'rate',
                discountRate: data.discountRate == null ? 0 : Number(data.discountRate),
                discountAmount: data.discountAmount == null ? 0 : Number(data.discountAmount),
                receivedAmount: data.receivedAmount == null ? 0 : Number(data.receivedAmount),
                depositAmount: data.depositAmount == null ? 0 : Number(data.depositAmount),
                remark: data.remark || '',
            })
            rows.value = (data.items || []).map(item => ({
                ...newRow(),
                productId: item.productId,
                skuId: item.skuId || undefined,
                unitId: item.unitId || undefined,
                productName: item.productName || '',
                unitName: item.unitName || '',
                qty: item.qty == null ? 1 : Number(item.qty),
                price: item.price == null ? null : Number(item.price),
                taxRate: item.taxRate == null ? null : Number(item.taxRate),
                includeTax: item.includeTax || '0',
                // 编辑时保留已存单价，不自动取价
                manualPrice: true,
                remark: item.remark || '',
            }))
            return fillRowOptionsForEdit()
        })
        .then(() => {
            formRef.value?.clearValidate()
        })
        .catch(err => {
            console.log('销售订单详情加载失败', err)
        })
}

// 弹窗打开时：加载下拉数据，再回填详情或新增空行
watch(() => props.visible, visible => {
    if (!visible) return
    resetForm()
    loadOptions()
        .then(() => (props.orderId ? loadDetail(props.orderId) : (rows.value = [newRow()])))
        .catch(err => {
            console.log('销售订单弹窗数据加载失败', err)
        })
})

// ---------------- 提交 ----------------
const close = () => {
    emit('update:visible', false)
}

const validateRows = () => {
    if (rows.value.length === 0) {
        message.warning('请至少添加一行明细')
        return false
    }
    for (let i = 0; i < rows.value.length; i++) {
        const row = rows.value[i]
        const line = i + 1
        if (!row.productId) {
            message.warning(`第 ${line} 行请选择商品`)
            return false
        }
        if (!row.unitId) {
            message.warning(`第 ${line} 行请选择单位`)
            return false
        }
        if (row.qty === null || row.qty === undefined || Number(row.qty) <= 0) {
            message.warning(`第 ${line} 行数量必须大于0`)
            return false
        }
        if (row.price === null || row.price === undefined || row.price === '') {
            message.warning(`第 ${line} 行单价不能为空`)
            return false
        }
    }
    return true
}

const onSubmit = () => {
    formRef.value.validate()
        .then(() => {
            if (!validateRows()) return null
            if (form.discountMode === 'amount' && Number(form.discountAmount || 0) > totals.value.totalTaxAmount) {
                message.warning('优惠金额不能大于价税合计')
                return null
            }
            return {
                customerId: form.customerId,
                salerId: form.salerId,
                bizDate: form.bizDate.format('YYYY-MM-DD'),
                discountRate: form.discountMode === 'rate' ? Number(form.discountRate || 0) : null,
                discountAmount: form.discountMode === 'amount' ? Number(form.discountAmount || 0) : null,
                receivedAmount: Number(form.receivedAmount || 0),
                depositAmount: Number(form.depositAmount || 0),
                payType: form.payType || null,
                remark: form.remark || '',
                items: rows.value.map(row => ({
                    productId: row.productId,
                    skuId: row.skuId || null,
                    unitId: row.unitId,
                    qty: Number(row.qty),
                    price: Number(row.price),
                    taxRate: row.taxRate === null || row.taxRate === undefined ? null : Number(row.taxRate),
                    remark: row.remark || '',
                })),
            }
        })
        .then(payload => {
            if (!payload) return
            submitting.value = true
            return props.orderId
                ? updateSaleOrder(props.orderId, payload)
                : addSaleOrder(payload)
        })
        .then(() => {
            message.success(props.orderId ? '修改成功' : '新增成功')
            emit('saved')
            close()
        })
        .catch(err => {
            // 表单校验失败时不提示，只处理接口错误
            if (err && err.errorFields) return
            message.error('保存失败')
            console.log('销售订单保存失败', err)
        })
        .finally(() => {
            submitting.value = false
        })
}
</script>

<style scoped>
.detail-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 8px 0;
}

.detail-title {
  font-weight: 500;
}

.totals {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 28px;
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
</style>
