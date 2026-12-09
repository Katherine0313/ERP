<template>
  <a-modal
      :visible="visible"
      title="资金单详情"
      width="1180px"
      :footer="null"
      @cancel="close"
  >
    <a-spin :spinning="loading">
      <template v-if="bill.id">
        <a-descriptions bordered size="small" :column="3">
          <a-descriptions-item label="单号">{{ bill.billNo || '-' }}</a-descriptions-item>
          <a-descriptions-item label="单据类型">{{ FINANCE_BILL_TYPE[bill.billType] || bill.billType || '-' }}</a-descriptions-item>
          <a-descriptions-item label="状态">
            <a-tag :color="statusOf(bill.status).color">{{ statusOf(bill.status).text }}</a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="业务日期">{{ formatDateTime(bill.bizDate) }}</a-descriptions-item>
          <a-descriptions-item label="客户">{{ bill.customerName || bill.customerId || '-' }}</a-descriptions-item>
          <a-descriptions-item label="收支类别">{{ bill.inoutItemName || bill.inoutItemId || '-' }}</a-descriptions-item>
          <a-descriptions-item label="单据金额">{{ formatAmount(bill.totalAmount) }}</a-descriptions-item>
          <a-descriptions-item label="审核时间">{{ formatDateTime(bill.auditTime) }}</a-descriptions-item>
          <a-descriptions-item label="冲销时间">{{ formatDateTime(bill.reverseTime) }}</a-descriptions-item>
          <a-descriptions-item label="创建时间">{{ formatDateTime(bill.createTime) }}</a-descriptions-item>
          <a-descriptions-item label="备注" :span="2">{{ bill.remark || '-' }}</a-descriptions-item>
        </a-descriptions>

        <div class="amount-summary">
          <span>已核销金额：{{ formatAmount(detail.settledAmount) }}</span>
          <span>未核销金额：{{ formatAmount(detail.unsettledAmount) }}</span>
        </div>

        <div class="section-title">账户分录</div>
        <a-table
            :data-source="entries"
            :columns="entryColumns"
            :pagination="false"
            row-key="id"
            size="small"
            bordered
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'direction'">
              <a-tag :color="directionOf(record.direction).color">{{ directionOf(record.direction).text }}</a-tag>
            </template>
            <template v-else-if="column.key === 'amount'">{{ formatAmount(record.amount) }}</template>
            <template v-else-if="column.key === 'remark'">{{ record.remark || '-' }}</template>
          </template>
        </a-table>

        <div class="section-title">账户流水（不可变）</div>
        <a-table
            :data-source="flows"
            :columns="flowColumns"
            :pagination="false"
            row-key="id"
            size="small"
            bordered
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'occurredAt'">{{ formatDateTime(record.occurredAt) }}</template>
            <template v-else-if="column.key === 'flowKind'">{{ flowKindText(record.flowKind) }}</template>
            <template v-else-if="column.key === 'direction'">
              <a-tag :color="directionOf(record.direction).color">{{ directionOf(record.direction).text }}</a-tag>
            </template>
            <template v-else-if="flowAmountColumns.includes(column.key)">
              {{ formatAmount(record[column.key]) }}
            </template>
            <template v-else-if="column.key === 'remark'">{{ record.remark || '-' }}</template>
          </template>
        </a-table>

        <div class="section-title">核销记录</div>
        <a-table
            :data-source="settlements"
            :columns="settlementColumns"
            :pagination="false"
            row-key="id"
            size="small"
            bordered
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'receivable'">{{ receivableText(record) }}</template>
            <template v-else-if="column.key === 'billType'">
              {{ FINANCE_BILL_TYPE[record.settleType || record.billType] || record.settleType || record.billType || '-' }}
            </template>
            <template v-else-if="column.key === 'actionType'">{{ settlementKind(record) }}</template>
            <template v-else-if="column.key === 'amount'">{{ formatAmount(record.amount) }}</template>
            <template v-else-if="column.key === 'time'">{{ settlementTime(record) }}</template>
            <template v-else-if="column.key === 'remark'">{{ record.remark || '-' }}</template>
          </template>
        </a-table>
      </template>
      <a-empty v-else-if="!loading" description="暂无资金单详情" />
    </a-spin>
  </a-modal>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { getFinanceBill } from '@/api/finance/bill.js'
import { FINANCE_BILL_STATUS, FINANCE_BILL_TYPE, FINANCE_DIRECTION } from '@/utils/dict.js'
import { formatAmount } from '@/utils/number.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  billId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible'])
const loading = ref(false)
const detail = ref(null)

const bill = computed(() => detail.value?.bill || detail.value || {})
const entries = computed(() => detail.value?.entries || [])
const flows = computed(() => detail.value?.flows || [])
const settlements = computed(() => detail.value?.settlements || [])

const entryColumns = [
  { title: '账户', dataIndex: 'accountName', key: 'accountName' },
  { title: '方向', dataIndex: 'direction', key: 'direction' },
  { title: '金额', dataIndex: 'amount', key: 'amount' },
  { title: '备注', dataIndex: 'remark', key: 'remark' },
]
const flowColumns = [
  { title: '过账时间', dataIndex: 'occurredAt', key: 'occurredAt' },
  { title: '账户', dataIndex: 'accountName', key: 'accountName' },
  { title: '流水类型', dataIndex: 'flowKind', key: 'flowKind' },
  { title: '方向', dataIndex: 'direction', key: 'direction' },
  { title: '金额', dataIndex: 'amount', key: 'amount' },
  { title: '变动前余额', dataIndex: 'balanceBefore', key: 'balanceBefore' },
  { title: '变动后余额', dataIndex: 'balanceAfter', key: 'balanceAfter' },
  { title: '来源单号', dataIndex: 'sourceNo', key: 'sourceNo' },
  { title: '摘要', dataIndex: 'remark', key: 'remark' },
]
const settlementColumns = [
  { title: '核销单号', dataIndex: 'settlementNo', key: 'settlementNo' },
  { title: '应收记录', key: 'receivable' },
  { title: '核销单据类型', dataIndex: 'settleType', key: 'billType' },
  { title: '核销类型', key: 'actionType' },
  { title: '核销金额', dataIndex: 'amount', key: 'amount' },
  { title: '核销时间', key: 'time' },
  { title: '备注', dataIndex: 'remark', key: 'remark' },
]
const flowAmountColumns = ['amount', 'balanceBefore', 'balanceAfter']

const statusOf = value => FINANCE_BILL_STATUS[value] || { text: value || '-', color: 'default' }
const directionOf = value => FINANCE_DIRECTION[value] || { text: value || '-', color: 'default' }
const formatDateTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
const flowKindText = value => ({ NORMAL: '正常', REVERSE: '冲销' }[value] || value || '-')
const settlementKind = record => ({
  APPLY: '核销',
  REVERSE: '取消核销',
}[record.action || record.actionType] || record.action || record.actionType || '-')
const receivableText = record => record.receivableSourceNo || record.sourceNo || record.receivableNo || record.receivableId || '-'
const settlementTime = record => formatDateTime(record.bizDate || record.occurredAt || record.createTime)

const close = () => {
  emit('update:visible', false)
}

watch(() => props.visible, visible => {
  if (!visible) return
  detail.value = null
  if (!props.billId) return
  loading.value = true
  getFinanceBill(props.billId)
      .then(res => {
        detail.value = res.data.data || {}
      })
      .catch(err => {
        console.log('资金单详情加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
})
</script>

<style scoped>
.amount-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 24px;
  margin: 16px 0;
  padding: 10px 12px;
  background: #fafafa;
  border-radius: 4px;
}

.section-title {
  margin: 16px 0 8px;
  font-weight: 600;
}
</style>
