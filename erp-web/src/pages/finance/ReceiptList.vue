<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="单号 / 备注" allow-clear style="width: 180px" />
        </a-form-item>
        <a-form-item>
          <a-select
              v-model:value="customerId"
              show-search
              option-filter-prop="label"
              allow-clear
              placeholder="全部客户"
              style="width: 200px"
              :options="customerSelectOptions"
          />
        </a-form-item>
        <a-form-item>
          <a-select
              v-model:value="status"
              allow-clear
              placeholder="全部状态"
              style="width: 120px"
              :options="statusOptions"
          />
        </a-form-item>
        <a-form-item>
          <a-range-picker v-model:value="bizDateRange" value-format="YYYY-MM-DD" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch"><SearchOutlined />搜索</a-button>
        </a-form-item>
        <a-form-item>
          <a-button @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>
      <div class="toolbar">
        <a-space wrap>
          <a-button type="primary" @click="onCreate">新增{{ billLabel }}</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <BillEditModal
        v-model:visible="editVisible"
        :bill-id="editingId"
        :bill-type="BILL_TYPE"
        :initial-customer-id="routeCustomerId"
        @saved="onSaved"
    />
    <BillAuditModal
        v-model:visible="auditVisible"
        :bill-id="auditingId"
        :bill-type="BILL_TYPE"
        @audited="onAudited"
    />
    <BillDetailModal v-model:visible="detailVisible" :bill-id="detailId" />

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
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-else-if="['bizDate', 'auditTime', 'createTime'].includes(column.key)">
          {{ formatDateTime(record[column.key]) }}
        </template>
        <template v-else-if="column.key === 'totalAmount'">{{ formatAmount(record.totalAmount) }}</template>
        <template v-else-if="column.key === 'status'">
          <a-tag :color="statusOf(record.status).color">{{ statusOf(record.status).text }}</a-tag>
        </template>
        <template v-else-if="column.key === 'remark'">{{ record.remark || '-' }}</template>
        <template v-else-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onView(record)">查看</a-button>
          <template v-if="record.status === '0'">
            <a-button type="link" size="small" @click="onEdit(record)">编辑</a-button>
            <a-button type="link" size="small" @click="onAudit(record)">审核</a-button>
            <a-button type="link" size="small" danger @click="onVoid(record)">作废</a-button>
            <a-button type="link" size="small" danger @click="onDelete(record)">删除</a-button>
          </template>
          <a-button v-else-if="record.status === '1'" type="link" size="small" danger @click="onReverse(record)">
            冲销
          </a-button>
        </template>
      </template>
    </a-table>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { SearchOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import { message, Modal } from 'ant-design-vue'
import {
  deleteFinanceBill,
  pageFinanceBill,
  reverseFinanceBill,
  voidFinanceBill,
} from '@/api/finance/bill.js'
import { listCustomer } from '@/api/basic/customer.js'
import { FINANCE_BILL_STATUS, FINANCE_BILL_TYPE } from '@/utils/dict.js'
import { formatAmount } from '@/utils/number.js'
import BillEditModal from './modules/BillEditModal.vue'
import BillAuditModal from './modules/BillAuditModal.vue'
import BillDetailModal from './modules/BillDetailModal.vue'

const BILL_TYPE = 'RECEIPT'
const route = useRoute()
const routeCustomer = Number(route.query.customerId)
const routeCustomerId = Number.isFinite(routeCustomer) && routeCustomer > 0 ? routeCustomer : undefined
const billLabel = FINANCE_BILL_TYPE[BILL_TYPE]
const data = ref([])
const loading = ref(false)
const keyword = ref('')
const customerId = ref(undefined)
const status = ref(undefined)
const bizDateRange = ref(undefined)
const customers = ref([])
const pagination = ref({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  showTotal: total => `共 ${total} 条`,
})

const statusOptions = Object.keys(FINANCE_BILL_STATUS).map(value => ({
  value,
  label: FINANCE_BILL_STATUS[value].text,
}))
const customerSelectOptions = computed(() => customers.value.map(item => ({
  value: item.id,
  label: item.customerNo ? `${item.name}（${item.customerNo}）` : item.name,
})))
const columns = [
  { title: '序号', key: 'index' },
  { title: '单号', dataIndex: 'billNo', key: 'billNo' },
  { title: '业务日期', dataIndex: 'bizDate', key: 'bizDate' },
  { title: '客户', dataIndex: 'customerName', key: 'customerName' },
  { title: '收款金额', dataIndex: 'totalAmount', key: 'totalAmount' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '审核时间', dataIndex: 'auditTime', key: 'auditTime' },
  { title: '备注', dataIndex: 'remark', key: 'remark' },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime' },
  { title: '操作', key: 'action' },
]

const formatDateTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
const statusOf = value => FINANCE_BILL_STATUS[value] || { text: value || '-', color: 'default' }
const buildQuery = () => {
  const params = {
    billType: BILL_TYPE,
    keyword: keyword.value || undefined,
    customerId: customerId.value,
    status: status.value,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }
  if (bizDateRange.value?.length === 2) {
    params.bizDateStart = bizDateRange.value[0]
    params.bizDateEnd = bizDateRange.value[1]
  }
  return params
}

const loadData = () => {
  loading.value = true
  pageFinanceBill(buildQuery())
      .then(res => {
        const page = res.data.data || {}
        data.value = page.records || []
        pagination.value.total = Number(page.total || 0)
      })
      .catch(err => {
        console.log('收款单列表加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
}
const handleTableChange = pag => {
  pagination.value.current = pag.current
  pagination.value.pageSize = pag.pageSize
  loadData()
}
const handleSearch = () => {
  pagination.value.current = 1
  loadData()
}
const handleReset = () => {
  keyword.value = ''
  customerId.value = undefined
  status.value = undefined
  bizDateRange.value = undefined
  handleSearch()
}

const editVisible = ref(false)
const editingId = ref(null)
const onCreate = () => {
  editingId.value = null
  editVisible.value = true
}
const onEdit = record => {
  editingId.value = record.id
  editVisible.value = true
}
const onSaved = () => {
  editVisible.value = false
  loadData()
}

const auditVisible = ref(false)
const auditingId = ref(null)
const onAudit = record => {
  auditingId.value = record.id
  auditVisible.value = true
}
const onAudited = () => {
  auditVisible.value = false
  loadData()
}

const detailVisible = ref(false)
const detailId = ref(null)
const onView = record => {
  detailId.value = record.id
  detailVisible.value = true
}

const confirmAction = ({ title, content, okType, action, successText }) => {
  Modal.confirm({
    title,
    content,
    okText: '确定',
    cancelText: '取消',
    okType,
    onOk() {
      return action()
          .then(() => {
            message.success(successText)
            loadData()
          })
          .catch(err => {
            console.log('收款单操作失败', err)
          })
    },
  })
}
const onReverse = record => confirmAction({
  title: '冲销确认',
  content: `确定冲销收款单「${record.billNo}」吗？将新增反向流水，原单保持只读。`,
  okType: 'danger',
  action: () => reverseFinanceBill(record.id),
  successText: '冲销成功',
})
const onVoid = record => confirmAction({
  title: '作废确认',
  content: `确定作废收款单「${record.billNo}」吗？`,
  okType: 'danger',
  action: () => voidFinanceBill(record.id),
  successText: '作废成功',
})
const onDelete = record => confirmAction({
  title: '删除确认',
  content: `确定删除收款单草稿「${record.billNo}」吗？`,
  okType: 'danger',
  action: () => deleteFinanceBill(record.id),
  successText: '删除成功',
})

onMounted(() => {
  listCustomer()
      .then(res => {
        customers.value = res.data.data || []
      })
      .catch(err => {
        console.log('客户下拉加载失败', err)
      })
  loadData()
  if (routeCustomerId) onCreate()
})
</script>

<style scoped>
.head {
  margin: 10px 0;
}

.toolbar {
  margin-top: 10px;
}
</style>
