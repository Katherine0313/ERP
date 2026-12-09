<template>
  <div>
    <a-alert
        :message="isReceipt ? '仅可核销该客户的正数应收，未核销部分形成预收。' : '仅可核销该客户的待退负应收，退款合计必须等于核销合计。'"
        type="info"
        show-icon
        class="settlement-tip"
    />
    <a-table
        :data-source="rows"
        :columns="columns"
        :loading="loading"
        :pagination="false"
        row-key="id"
        size="small"
        bordered
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'bizDate'">
          {{ formatDate(record.bizDate) }}
        </template>
        <template v-else-if="amountColumns.includes(column.key)">
          {{ formatAmount(record[column.key]) }}
        </template>
        <template v-else-if="column.key === 'availableAmount'">
          {{ formatAmount(availableAmount(record)) }}
        </template>
        <template v-else-if="column.key === 'settleAmount'">
          <a-input-number
              v-model:value="record.settleAmount"
              :min="0.01"
              :max="availableAmount(record)"
              :precision="2"
              style="width: 100%"
              placeholder="本次核销"
          />
        </template>
        <template v-else-if="column.key === 'sourceNo'">
          {{ record.sourceNo || record.orderNo || '-' }}
        </template>
      </template>
    </a-table>

    <div class="settlement-summary">
      <span>{{ isReceipt ? '本次到账' : '本次退款' }}：{{ formatAmount(totalAmount) }}</span>
      <span>本次核销：{{ formatAmount(settledTotal) }}</span>
      <span>{{ isReceipt ? '形成预收' : '退款差额' }}：{{ formatAmount(difference) }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { message } from 'ant-design-vue'
import { listOpenFinanceReceivable } from '@/api/finance/receivable.js'
import { formatAmount } from '@/utils/number.js'

const props = defineProps({
  billType: { type: String, required: true },
  customerId: { type: [Number, String], default: null },
  totalAmount: { type: [Number, String], default: 0 },
})

const rows = ref([])
const loading = ref(false)
const isReceipt = computed(() => props.billType === 'RECEIPT')
const amountColumns = ['orderAmount', 'returnAmount', 'receivedAmount', 'refundAmount']
const columns = [
  { title: '来源单号', dataIndex: 'sourceNo', key: 'sourceNo' },
  { title: '业务日期', dataIndex: 'bizDate', key: 'bizDate' },
  { title: '订单应收', dataIndex: 'orderAmount', key: 'orderAmount' },
  { title: '退货冲减', dataIndex: 'returnAmount', key: 'returnAmount' },
  { title: '已核销收款', dataIndex: 'receivedAmount', key: 'receivedAmount' },
  { title: '已核销退款', dataIndex: 'refundAmount', key: 'refundAmount' },
  { title: '可核销金额', key: 'availableAmount' },
  { title: '本次核销', key: 'settleAmount' },
]

const round2 = value => Math.round((Number(value) + Number.EPSILON) * 100) / 100
const availableAmount = record => {
  const balance = Number(record.balance || 0)
  return isReceipt.value ? Math.max(balance, 0) : Math.max(-balance, 0)
}
const settledTotal = computed(() => round2(rows.value.reduce(
  (total, row) => total + Number(row.settleAmount || 0),
  0,
)))
const difference = computed(() => round2(Number(props.totalAmount || 0) - settledTotal.value))
const formatDate = value => value ? dayjs(value).format('YYYY-MM-DD') : '-'

const loadData = () => {
  rows.value = []
  if (!props.customerId) return Promise.resolve()
  loading.value = true
  return listOpenFinanceReceivable({
    customerId: props.customerId,
    balanceSign: isReceipt.value ? 'POSITIVE' : 'NEGATIVE',
  })
      .then(res => {
        const data = res.data.data || []
        const list = Array.isArray(data) ? data : (data.records || [])
        rows.value = list
            .filter(item => {
              const balance = Number(item.balance || 0)
              return isReceipt.value ? balance > 0 : balance < 0
            })
            .map(item => ({ ...item, settleAmount: null }))
      })
      .catch(err => {
        console.log('可核销应收加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
}

watch(() => [props.customerId, props.billType], loadData, { immediate: true })

const getSettlements = () => rows.value
    .filter(row => row.settleAmount !== null && row.settleAmount !== undefined && Number(row.settleAmount) > 0)
    .map(row => ({
      receivableId: row.id,
      amount: Number(Number(row.settleAmount).toFixed(2)),
    }))

const validate = () => {
  for (let index = 0; index < rows.value.length; index++) {
    const row = rows.value[index]
    if (row.settleAmount === null || row.settleAmount === undefined || row.settleAmount === '') continue
    const amount = Number(row.settleAmount)
    if (!Number.isFinite(amount) || amount < 0.01) {
      message.warning(`第 ${index + 1} 行核销金额必须不小于 0.01`)
      return false
    }
    if (amount > availableAmount(row)) {
      message.warning(`第 ${index + 1} 行核销金额不能超过可核销金额`)
      return false
    }
  }
  if (!isReceipt.value && getSettlements().length === 0) {
    message.warning('退款单必须选择待退应收进行核销')
    return false
  }
  if (isReceipt.value && settledTotal.value > Number(props.totalAmount || 0)) {
    message.warning('核销合计不能超过本次到账金额')
    return false
  }
  if (!isReceipt.value && Math.abs(difference.value) >= 0.01) {
    message.warning('退款合计必须等于核销合计')
    return false
  }
  return true
}

defineExpose({ validate, getSettlements, reload: loadData })
</script>

<style scoped>
.settlement-tip {
  margin-bottom: 8px;
}

.settlement-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 24px;
  margin-top: 12px;
  padding: 10px 12px;
  background: #fafafa;
  border-radius: 4px;
}
</style>
