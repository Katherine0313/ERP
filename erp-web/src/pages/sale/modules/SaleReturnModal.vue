<template>
  <a-modal
      :visible="visible"
      :title="returnId ? '修改销售退货单' : '新增销售退货单'"
      width="1180px"
      :confirm-loading="submitting"
      ok-text="保存草稿"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-spin :spinning="loading">
      <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
        <a-row :gutter="16">
          <a-col :span="10">
            <a-form-item label="源销售订单" name="sourceOrderId">
              <a-select
                  v-model:value="form.sourceOrderId"
                  show-search
                  option-filter-prop="label"
                  :options="orderOptions"
                  :disabled="!!returnId"
                  placeholder="仅可选择已审核销售订单"
                  @change="onSourceOrderChange"
              />
            </a-form-item>
          </a-col>
          <a-col :span="5">
            <a-form-item label="业务日期" name="bizDate">
              <a-date-picker v-model:value="form.bizDate" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="9">
            <a-form-item label="备注" name="remark">
              <a-input v-model:value="form.remark" :maxlength="500" placeholder="退货原因等" />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>

      <template v-if="sourceOrder">
        <a-descriptions bordered size="small" :column="4" class="source-info">
          <a-descriptions-item label="订单号">{{ sourceOrder.orderNo }}</a-descriptions-item>
          <a-descriptions-item label="客户">{{ sourceOrder.customerName || '-' }}</a-descriptions-item>
          <a-descriptions-item label="销售员">{{ sourceOrder.salerName || '-' }}</a-descriptions-item>
          <a-descriptions-item label="应收总额">{{ formatAmount(sourceOrder.finalAmount) }}</a-descriptions-item>
        </a-descriptions>

        <a-table
            :columns="columns"
            :data-source="rows"
            :pagination="false"
            row-key="id"
            size="small"
            bordered
            :scroll="{ x: 1350 }"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'productName'">{{ record.productName || '-' }}</template>
            <template v-else-if="column.key === 'specText'">{{ record.specText || '-' }}</template>
            <template v-else-if="column.key === 'unitName'">{{ record.unitName || '-' }}</template>
            <template v-else-if="column.key === 'sourceQty'">{{ formatQuantity(record.sourceQty) }}</template>
            <template v-else-if="column.key === 'returnedQty'">{{ formatQuantity(record.returnedQty) }}</template>
            <template v-else-if="column.key === 'availableQty'">{{ formatQuantity(record.availableQty) }}</template>
            <template v-else-if="column.key === 'price'">{{ formatAmount(record.price) }}</template>
            <template v-else-if="column.key === 'taxRate'">{{ formatTaxRate(record.taxRate) }}</template>
            <template v-else-if="column.key === 'qty'">
              <a-input-number
                  v-model:value="record.qty"
                  :min="0"
                  :max="Number(record.availableQty || 0)"
                  :precision="4"
                  style="width: 100%"
              />
            </template>
            <template v-else-if="column.key === 'amount'">{{ formatAmount(rowAmount(record)) }}</template>
            <template v-else-if="column.key === 'taxAmount'">{{ formatAmount(rowTaxAmount(record)) }}</template>
            <template v-else-if="column.key === 'taxTotalAmount'">{{ formatAmount(rowTaxTotal(record)) }}</template>
            <template v-else-if="column.key === 'remark'">
              <a-input v-model:value="record.remark" :maxlength="500" placeholder="备注" />
            </template>
          </template>
        </a-table>

        <div class="fees">
          <div class="fee-item">
            <span class="fee-label">退还保险费</span>
            <a-input-number
                v-model:value="insuranceAmount"
                :min="0"
                :max="Number(sourceFees.INSURANCE || 0)"
                :precision="2"
                style="width: 160px"
                @change="onInsuranceChange"
            />
            <span class="fee-hint">源单保险费 {{ formatAmount(sourceFees.INSURANCE) }}</span>
          </div>
          <div class="fee-item">
            <span class="fee-label">退还运费</span>
            <a-input-number :value="freightAmount" :precision="2" disabled style="width: 160px" />
            <span class="fee-hint">整单全退才退运费</span>
          </div>
        </div>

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
            <span class="total-value">{{ formatAmount(totals.taxAmount) }}</span>
          </div>
          <div class="total-item">
            <span class="total-label">价税合计</span>
            <span class="total-value">{{ formatAmount(totals.totalTaxAmount) }}</span>
          </div>
          <div class="total-item">
            <span class="total-label">分摊优惠</span>
            <span class="total-value">{{ formatAmount(totals.discount) }}</span>
          </div>
          <div class="total-item">
            <span class="total-label">退还费用</span>
            <span class="total-value">{{ formatAmount(totals.feeTotal) }}</span>
          </div>
          <div class="total-item">
            <span class="total-label">应退合计</span>
            <span class="total-value strong">{{ formatAmount(totals.finalAmount) }}</span>
          </div>
        </div>
      </template>
      <a-empty v-else description="请选择已审核的源销售订单" />
    </a-spin>
  </a-modal>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { message } from 'ant-design-vue'
import { getSaleOrder, pageSaleOrder } from '@/api/sale/order.js'
import {
    addSaleReturn,
    getAvailableReturnItems,
    getSaleReturn,
    updateSaleReturn,
} from '@/api/sale/return.js'
import { formatAmount, formatQuantity, formatTaxRate } from '@/utils/number.js'

const props = defineProps({
    visible: { type: Boolean, default: false },
    returnId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const loading = ref(false)

const orderOptions = ref([])
const sourceOrder = ref(null)
const sourceFees = ref({ INSURANCE: 0, FREIGHT: 0 })
const rows = ref([])

const form = reactive({
    sourceOrderId: undefined,
    bizDate: null,
    remark: '',
})

const formRules = {
    sourceOrderId: [{ required: true, message: '请选择源销售订单', trigger: 'change' }],
    bizDate: [{ required: true, message: '请选择业务日期', trigger: 'change' }],
}

const insuranceAmount = ref(0)
const insuranceManual = ref(false)
const freightAmount = ref(0)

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

const validRows = computed(() => rows.value.filter(row => Number(row.qty || 0) > 0))

const totals = computed(() => {
    let totalQty = 0
    let totalAmount = 0
    let taxAmount = 0
    let totalTaxAmount = 0
    for (const row of validRows.value) {
        totalQty = round6(totalQty + Number(row.qty || 0))
        totalAmount = round6(totalAmount + rowAmount(row))
        taxAmount = round6(taxAmount + rowTaxAmount(row))
        totalTaxAmount = round6(totalTaxAmount + rowTaxTotal(row))
    }
    const discount = Math.max(0, Number(sourceOrder.value?.discountAmount || 0))
    const feeTotal = round6(Number(insuranceAmount.value || 0) + Number(freightAmount.value || 0))
    const finalAmount = round6(totalTaxAmount - discount + feeTotal)
    return { totalQty, totalAmount, taxAmount, totalTaxAmount, discount, feeTotal, finalAmount }
})

const computedInsurance = computed(() => {
    const sourceQty = Number(sourceOrder.value?.totalQty || 0)
    if (sourceQty <= 0 || Number(sourceFees.value.INSURANCE || 0) <= 0) {
        return 0
    }
    return round6(Number(sourceFees.value.INSURANCE) * totals.value.totalQty / sourceQty)
})

watch(computedInsurance, value => {
    if (!insuranceManual.value) {
        insuranceAmount.value = value
    }
})

const isFullReturn = computed(() => {
    if (rows.value.length === 0) {
        return false
    }
    return rows.value.every(row => {
        const returned = Number(row.qty || 0) + Number(row.returnedQty || 0)
        return returned >= Number(row.sourceQty || 0) - 0.00005
    })
})

watch(isFullReturn, full => {
    freightAmount.value = full ? round6(sourceFees.value.FREIGHT) : 0
})

const onInsuranceChange = () => {
    insuranceManual.value = true
}

const loadApprovedOrders = () => {
    return pageSaleOrder({ status: '1', pageNum: 1, pageSize: 100 })
        .then(res => {
            orderOptions.value = (res.data.data.records || []).map(item => ({
                value: item.id,
                label: item.customerName
                    ? `${item.orderNo}（${item.customerName}）`
                    : item.orderNo,
            }))
        })
}

const onSourceOrderChange = () => {
    if (!form.sourceOrderId) return
    loading.value = true
    loadSource(form.sourceOrderId)
        .catch(err => {
            console.log('源订单加载失败', err)
        })
        .finally(() => {
            loading.value = false
        })
}

const loadSource = (orderId) => {
    return Promise.all([getSaleOrder(orderId), getAvailableReturnItems(orderId)])
        .then(([orderRes, availableRes]) => {
            sourceOrder.value = orderRes.data.data
            const fees = { INSURANCE: 0, FREIGHT: 0 }
            for (const fee of sourceOrder.value.fees || []) {
                if (fee.feeType) {
                    fees[fee.feeType] = round6(Number(fees[fee.feeType] || 0) + Number(fee.amount || 0))
                }
            }
            sourceFees.value = fees
            rows.value = (availableRes.data.data || []).map(item => ({
                ...item,
                sourceQty: item.qty,
                qty: 0,
                remark: '',
            }))
            insuranceManual.value = false
            insuranceAmount.value = 0
            freightAmount.value = 0
            insuranceAmount.value = computedInsurance.value
            freightAmount.value = isFullReturn.value ? fees.FREIGHT : 0
        })
}

const resetForm = () => {
    Object.assign(form, {
        sourceOrderId: undefined,
        bizDate: dayjs(),
        remark: '',
    })
    sourceOrder.value = null
    sourceFees.value = { INSURANCE: 0, FREIGHT: 0 }
    rows.value = []
    insuranceAmount.value = 0
    insuranceManual.value = false
    freightAmount.value = 0
    formRef.value?.clearValidate()
}

const loadDetail = (id) => {
    return getSaleReturn(id)
        .then(res => {
            const data = res.data.data
            Object.assign(form, {
                sourceOrderId: data.sourceOrderId,
                bizDate: data.bizDate ? dayjs(data.bizDate) : dayjs(),
                remark: data.remark || '',
            })
            loading.value = true
            return loadSource(data.sourceOrderId).then(() => data)
        })
        .then(data => {
            const qtyMap = new Map((data.items || []).map(item => [item.sourceItemId, Number(item.qty || 0)]))
            rows.value = rows.value.map(row => ({
                ...row,
                qty: qtyMap.get(row.id) || 0,
            }))
            const insurance = (data.fees || []).find(fee => fee.feeType === 'INSURANCE')
            if (insurance) {
                insuranceAmount.value = round6(Number(insurance.amount || 0))
                insuranceManual.value = true
            }
        })
        .catch(err => {
            console.log('销售退货单详情加载失败', err)
        })
        .finally(() => {
            loading.value = false
        })
}

// 弹窗打开时：加载已审核订单，再回填详情
watch(() => props.visible, visible => {
    if (!visible) return
    resetForm()
    loading.value = true
    loadApprovedOrders()
        .then(() => (props.returnId ? loadDetail(props.returnId) : null))
        .catch(err => {
            console.log('销售退货单弹窗数据加载失败', err)
        })
        .finally(() => {
            loading.value = false
        })
})

const close = () => {
    emit('update:visible', false)
}

const validateRows = () => {
    if (validRows.value.length === 0) {
        message.warning('请至少录入一行退货数量')
        return false
    }
    for (const row of validRows.value) {
        const qty = Number(row.qty || 0)
        if (qty > Number(row.availableQty || 0)) {
            message.warning(`商品「${row.productName || ''}」可退数量为 ${formatQuantity(row.availableQty)}`)
            return false
        }
    }
    if (Number(insuranceAmount.value || 0) > Number(sourceFees.value.INSURANCE || 0)) {
        message.warning('退还保险费不能大于源订单保险费')
        return false
    }
    if (totals.value.finalAmount < 0) {
        message.warning('应退金额不能为负数')
        return false
    }
    return true
}

const onSubmit = () => {
    formRef.value.validate()
        .then(() => {
            if (!validateRows()) return null
            return {
                sourceOrderId: form.sourceOrderId,
                bizDate: form.bizDate.format('YYYY-MM-DD'),
                remark: form.remark || '',
                items: validRows.value.map(row => ({
                    sourceItemId: row.id,
                    qty: Number(row.qty),
                    remark: row.remark || '',
                })),
                fees: [
                    { feeType: 'INSURANCE', amount: Number(insuranceAmount.value || 0) },
                    { feeType: 'FREIGHT', amount: Number(freightAmount.value || 0) },
                ],
            }
        })
        .then(payload => {
            if (!payload) return
            submitting.value = true
            return props.returnId
                ? updateSaleReturn(props.returnId, payload)
                : addSaleReturn(payload)
        })
        .then(() => {
            message.success(props.returnId ? '修改成功' : '新增成功')
            emit('saved')
            close()
        })
        .catch(err => {
            // 表单校验失败时不提示，只处理接口错误
            if (err && err.errorFields) return
            message.error('保存失败')
            console.log('销售退货单保存失败', err)
        })
        .finally(() => {
            submitting.value = false
        })
}

const columns = [
    { title: '行号', dataIndex: 'lineNo', key: 'lineNo', width: 60, align: 'center' },
    { title: '商品', key: 'productName', width: 170 },
    { title: '规格', key: 'specText', width: 130 },
    { title: '单位', key: 'unitName', width: 80, align: 'center' },
    { title: '原数量', key: 'sourceQty', width: 90, align: 'right' },
    { title: '已退', key: 'returnedQty', width: 80, align: 'right' },
    { title: '可退', key: 'availableQty', width: 80, align: 'right' },
    { title: '单价', key: 'price', width: 100, align: 'right' },
    { title: '税率', key: 'taxRate', width: 80, align: 'right' },
    { title: '退货数量', key: 'qty', width: 110, align: 'right' },
    { title: '金额', key: 'amount', width: 100, align: 'right' },
    { title: '税额', key: 'taxAmount', width: 90, align: 'right' },
    { title: '价税合计', key: 'taxTotalAmount', width: 105, align: 'right' },
    { title: '备注', key: 'remark', width: 140 },
]
</script>

<style scoped>
.source-info {
  margin: 8px 0 12px;
}

.fees {
  display: flex;
  flex-wrap: wrap;
  gap: 16px 40px;
  margin-top: 12px;
  padding: 12px 16px;
  background: #fafafa;
  border-radius: 4px;
}

.fee-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.fee-label {
  color: #666;
}

.fee-hint {
  color: #999;
  font-size: 12px;
}

.totals {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 28px;
  margin-top: 12px;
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
