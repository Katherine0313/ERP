<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-select
              v-model:value="query.customerId"
              show-search
              option-filter-prop="label"
              allow-clear
              placeholder="全部客户"
              style="width: 200px"
              :options="customerOptions"
          />
        </a-form-item>
        <a-form-item>
          <a-input
              v-model:value="query.sourceNo"
              allow-clear
              placeholder="来源单号"
              style="width: 180px"
          />
        </a-form-item>
        <a-form-item>
          <a-select
              v-model:value="query.receivableStatus"
              allow-clear
              placeholder="全部状态"
              style="width: 130px"
              :options="statusOptions"
          />
        </a-form-item>
        <a-form-item>
          <a-range-picker v-model:value="bizDateRange" value-format="YYYY-MM-DD" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch">
            <SearchOutlined />
            搜索
          </a-button>
        </a-form-item>
        <a-form-item>
          <a-button @click="handleReset">重置</a-button>
        </a-form-item>
        <a-form-item>
          <a-button @click="loadData">刷新</a-button>
        </a-form-item>
      </a-form>
    </div>

    <a-table
        :data-source="data"
        :columns="columns"
        :loading="loading"
        :pagination="pagination"
        row-key="id"
        size="middle"
        bordered
        @change="handleTableChange"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'bizDate'">
          {{ formatDate(record.bizDate) }}
        </template>
        <template v-else-if="amountColumns.includes(column.key)">
          {{ formatAmount(record[column.key]) }}
        </template>
        <template v-else-if="column.key === 'balance'">
          <a-space size="small">
            <span>{{ formatAmount(record.balance) }}</span>
            <a-tag :color="balanceStatus(record.balance).color">
              {{ balanceStatus(record.balance).text }}
            </a-tag>
          </a-space>
        </template>
        <template v-else-if="column.key === 'receivableStatus'">
          <a-tag :color="receivableStatusOf(record.receivableStatus).color">
            {{ receivableStatusOf(record.receivableStatus).text }}
          </a-tag>
        </template>
        <template v-else-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onView(record)">查看详情</a-button>
        </template>
      </template>
    </a-table>

    <a-modal
        :visible="detailVisible"
        title="应收详情"
        width="760px"
        :footer="null"
        @cancel="closeDetail"
    >
      <a-spin :spinning="detailLoading">
        <a-descriptions v-if="detail" bordered size="small" :column="2">
          <a-descriptions-item label="应收ID">{{ detail.id ?? '-' }}</a-descriptions-item>
          <a-descriptions-item label="来源ID">{{ detail.sourceId ?? '-' }}</a-descriptions-item>
          <a-descriptions-item label="来源单号">{{ detail.sourceNo || '-' }}</a-descriptions-item>
          <a-descriptions-item label="业务日期">{{ formatDate(detail.bizDate) }}</a-descriptions-item>
          <a-descriptions-item label="客户">{{ detail.customerName || '-' }}</a-descriptions-item>
          <a-descriptions-item label="客户ID">{{ detail.customerId ?? '-' }}</a-descriptions-item>
          <a-descriptions-item label="订单应收">{{ formatAmount(detail.orderAmount) }}</a-descriptions-item>
          <a-descriptions-item label="退货冲减">{{ formatAmount(detail.returnAmount) }}</a-descriptions-item>
          <a-descriptions-item label="已核销收款">{{ formatAmount(detail.receivedAmount) }}</a-descriptions-item>
          <a-descriptions-item label="已核销退款">{{ formatAmount(detail.refundAmount) }}</a-descriptions-item>
          <a-descriptions-item label="当前余额">{{ formatAmount(detail.balance) }}</a-descriptions-item>
          <a-descriptions-item label="余额方向">
            <a-tag :color="balanceStatus(detail.balance).color">{{ balanceStatus(detail.balance).text }}</a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="应收状态" :span="2">
            <a-tag :color="receivableStatusOf(detail.receivableStatus).color">
              {{ receivableStatusOf(detail.receivableStatus).text }}
            </a-tag>
          </a-descriptions-item>
        </a-descriptions>
        <a-empty v-else-if="!detailLoading" description="暂无应收详情" />
      </a-spin>
    </a-modal>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import {
  getFinanceReceivable,
  pageFinanceReceivable,
} from '@/api/finance/receivable.js'
import { listCustomer } from '@/api/basic/customer.js'
import { formatAmount } from '@/utils/number.js'

const RECEIVABLE_STATUS = {
  ACTIVE: { text: '有效', color: 'green' },
  CANCELLED: { text: '已取消', color: 'default' },
}

const data = ref([])
const loading = ref(false)
const customers = ref([])
const bizDateRange = ref(undefined)
const query = reactive({
  customerId: undefined,
  sourceNo: '',
  receivableStatus: undefined,
})
const pagination = ref({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  showTotal: total => `共 ${total} 条`,
})

const customerOptions = computed(() => customers.value.map(item => ({
  value: item.id,
  label: item.customerNo ? `${item.name}（${item.customerNo}）` : item.name,
})))
const statusOptions = Object.keys(RECEIVABLE_STATUS).map(value => ({
  value,
  label: RECEIVABLE_STATUS[value].text,
}))

const amountColumns = ['orderAmount', 'returnAmount', 'receivedAmount', 'refundAmount']
const columns = [
  { title: '来源单号', dataIndex: 'sourceNo', key: 'sourceNo' },
  { title: '客户', dataIndex: 'customerName', key: 'customerName' },
  { title: '业务日期', dataIndex: 'bizDate', key: 'bizDate' },
  { title: '订单应收', dataIndex: 'orderAmount', key: 'orderAmount' },
  { title: '退货冲减', dataIndex: 'returnAmount', key: 'returnAmount' },
  { title: '已核销收款', dataIndex: 'receivedAmount', key: 'receivedAmount' },
  { title: '已核销退款', dataIndex: 'refundAmount', key: 'refundAmount' },
  { title: '当前余额', dataIndex: 'balance', key: 'balance' },
  { title: '状态', dataIndex: 'receivableStatus', key: 'receivableStatus' },
  { title: '操作', key: 'action' },
]

const formatDate = value => value ? dayjs(value).format('YYYY-MM-DD') : '-'
const receivableStatusOf = value => RECEIVABLE_STATUS[value] || {
  text: value || '-',
  color: 'default',
}
const balanceStatus = value => {
  if (value === null || value === undefined || value === '' || Number.isNaN(Number(value))) {
    return { text: '-', color: 'default' }
  }
  const balance = Number(value)
  if (balance > 0) return { text: '待收', color: 'orange' }
  if (balance < 0) return { text: '待退', color: 'red' }
  return { text: '已结清', color: 'green' }
}

const buildQuery = () => {
  const params = {
    customerId: query.customerId,
    sourceNo: query.sourceNo || undefined,
    receivableStatus: query.receivableStatus,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }
  if (bizDateRange.value && bizDateRange.value.length === 2) {
    params.bizDateStart = bizDateRange.value[0]
    params.bizDateEnd = bizDateRange.value[1]
  }
  return params
}

const loadData = () => {
  loading.value = true
  pageFinanceReceivable(buildQuery())
      .then(res => {
        const page = res.data.data || {}
        data.value = Array.isArray(page.records) ? page.records : []
        pagination.value.total = Number(page.total || 0)
      })
      .catch(err => {
        console.log('应收列表加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
}

const handleSearch = () => {
  pagination.value.current = 1
  loadData()
}

const handleReset = () => {
  query.customerId = undefined
  query.sourceNo = ''
  query.receivableStatus = undefined
  bizDateRange.value = undefined
  handleSearch()
}

const handleTableChange = pag => {
  pagination.value.current = pag.current
  pagination.value.pageSize = pag.pageSize
  loadData()
}

const loadCustomers = () => {
  listCustomer()
      .then(res => {
        customers.value = res.data.data || []
      })
      .catch(err => {
        console.log('客户下拉加载失败', err)
      })
}

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)

const onView = record => {
  detail.value = null
  detailVisible.value = true
  detailLoading.value = true
  getFinanceReceivable(record.id)
      .then(res => {
        detail.value = res.data.data
      })
      .catch(err => {
        console.log('应收详情加载失败', err)
      })
      .finally(() => {
        detailLoading.value = false
      })
}

const closeDetail = () => {
  detailVisible.value = false
}

onMounted(() => {
  loadCustomers()
  loadData()
})
</script>

<style scoped>
.head {
  margin: 10px 0;
}
</style>
