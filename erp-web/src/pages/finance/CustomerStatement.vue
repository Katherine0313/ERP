<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-select
              v-model:value="customerId"
              show-search
              option-filter-prop="label"
              allow-clear
              placeholder="请选择客户"
              style="width: 220px"
              :options="customerOptions"
              @change="onCustomerChange"
          />
        </a-form-item>
        <a-form-item>
          <a-range-picker v-model:value="dateRange" value-format="YYYY-MM-DD" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" :loading="loading" @click="handleSearch">
            <SearchOutlined />
            查询对账单
          </a-button>
        </a-form-item>
        <a-form-item>
          <a-button @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>
    </div>

    <a-empty v-if="!statement && !loading" description="请选择客户后查询对账单" />

    <a-spin :spinning="loading">
      <template v-if="statement">
        <div class="section-title">对账汇总</div>
        <a-descriptions bordered size="small" :column="3">
          <a-descriptions-item label="应收总额">
            {{ formatAmount(summaryValue('receivableAmount')) }}
          </a-descriptions-item>
          <a-descriptions-item label="待退总额">
            {{ formatAmount(summaryValue('refundDueAmount')) }}
          </a-descriptions-item>
          <a-descriptions-item label="预收余额">
            {{ formatAmount(summaryValue('advanceAmount')) }}
          </a-descriptions-item>
        </a-descriptions>

        <div class="section-title">对账明细</div>
        <a-table
            :data-source="records"
            :columns="columns"
            :pagination="false"
            :row-key="(record, index) => index"
            size="small"
            bordered
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'bizDate'">
              {{ formatDate(recordValue(record, 'bizDate')) }}
            </template>
            <template v-else-if="column.key === 'eventType'">
              {{ eventTypeText(recordValue(record, 'eventType')) }}
            </template>
            <template v-else-if="column.key === 'sourceNo'">
              {{ displayText(recordValue(record, 'sourceNo')) }}
            </template>
            <template v-else-if="amountColumns.includes(column.key)">
              {{ formatAmount(recordValue(record, column.key)) }}
            </template>
            <template v-else-if="column.key === 'remark'">
              {{ displayText(recordValue(record, 'remark')) }}
            </template>
          </template>
        </a-table>
      </template>
    </a-spin>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import { getCustomerStatement } from '@/api/finance/receivable.js'
import { listCustomer } from '@/api/basic/customer.js'
import { formatAmount } from '@/utils/number.js'

const SUMMARY_FIELDS = {
  receivableAmount: ['receivableAmount', 'receivableTotal', 'totalReceivable'],
  refundDueAmount: ['refundDueAmount', 'refundDueTotal', 'totalRefundDue'],
  advanceAmount: ['advanceAmount', 'advanceBalance', 'prepaidBalance', 'prepaymentBalance'],
}

const RECORD_FIELDS = {
  bizDate: ['bizDate', 'occurredAt', 'billDate', 'createTime'],
  eventType: ['eventType', 'recordType', 'bizType', 'sourceType', 'billType'],
  sourceNo: ['sourceNo', 'billNo', 'orderNo', 'settlementNo'],
  orderAmount: ['orderAmount', 'salesAmount'],
  returnAmount: ['returnAmount', 'returnedAmount'],
  receivedAmount: ['receivedAmount', 'receiptAmount'],
  refundAmount: ['refundAmount', 'refundedAmount'],
  advanceAmount: ['advanceAmount', 'prepaidAmount', 'prepaymentAmount'],
  balance: ['balance', 'balanceAfter', 'runningBalance'],
  remark: ['remark', 'description', 'memo'],
}

const EVENT_TYPES = {
  SALES_ORDER: '销售应收',
  SALES_RETURN: '销售退货',
  CUSTOMER_OPENING: '客户期初',
  RECEIPT: '收款',
  REFUND: '退款',
  RECEIVABLE: '应收',
  SETTLEMENT: '核销',
  SETTLEMENT_CANCEL: '取消核销',
  ADVANCE: '预收',
  ADVANCE_USE: '预收使用',
}

const customerId = ref(undefined)
const dateRange = ref(undefined)
const customers = ref([])
const loading = ref(false)
const statement = ref(null)

const customerOptions = computed(() => customers.value.map(item => ({
  value: item.id,
  label: item.customerNo ? `${item.name}（${item.customerNo}）` : item.name,
})))
const summary = computed(() => statement.value?.summary || {})
const records = computed(() => Array.isArray(statement.value?.records) ? statement.value.records : [])

const amountColumns = [
  'orderAmount',
  'returnAmount',
  'receivedAmount',
  'refundAmount',
  'advanceAmount',
  'balance',
]
const columns = [
  { title: '业务日期', key: 'bizDate' },
  { title: '业务类型', key: 'eventType' },
  { title: '来源单号', key: 'sourceNo' },
  { title: '订单应收', key: 'orderAmount' },
  { title: '退货冲减', key: 'returnAmount' },
  { title: '收款核销', key: 'receivedAmount' },
  { title: '退款核销', key: 'refundAmount' },
  { title: '预收变动', key: 'advanceAmount' },
  { title: '余额', key: 'balance' },
  { title: '摘要', key: 'remark' },
]

const firstValue = (source, fields) => {
  if (!source) return null
  for (const field of fields) {
    const value = source[field]
    if (value !== null && value !== undefined && value !== '') return value
  }
  return null
}
const summaryValue = key => firstValue(summary.value, SUMMARY_FIELDS[key])
const recordValue = (record, key) => firstValue(record, RECORD_FIELDS[key])
const displayText = value => value === null || value === undefined || value === '' ? '-' : value
const formatDate = value => value ? dayjs(value).format('YYYY-MM-DD') : '-'
const eventTypeText = value => EVENT_TYPES[value] || displayText(value)

const loadCustomers = () => {
  listCustomer()
      .then(res => {
        customers.value = res.data.data || []
        if (customers.value.length > 0) {
          customerId.value = customers.value[0].id
          handleSearch()
        }
      })
      .catch(err => {
        console.log('客户下拉加载失败', err)
      })
}

const handleSearch = () => {
  if (!customerId.value) {
    message.warning('请先选择客户')
    return
  }
  const params = {}
  if (dateRange.value && dateRange.value.length === 2) {
    params.dateStart = dateRange.value[0]
    params.dateEnd = dateRange.value[1]
  }

  statement.value = null
  loading.value = true
  getCustomerStatement(customerId.value, params)
      .then(res => {
        statement.value = res.data.data || { summary: {}, records: [] }
      })
      .catch(err => {
        console.log('客户对账单加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
}

const onCustomerChange = () => {
  statement.value = null
}

const handleReset = () => {
  customerId.value = undefined
  dateRange.value = undefined
  statement.value = null
}

onMounted(loadCustomers)
</script>

<style scoped>
.head {
  margin: 10px 0;
}

.section-title {
  margin: 16px 0 8px;
  font-weight: 600;
}
</style>
