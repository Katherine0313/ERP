<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="账户名称" allow-clear style="width: 200px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="accountType" placeholder="全部类型" allow-clear style="width: 140px"
                    :options="accountTypeOptions" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="status" placeholder="全部状态" allow-clear style="width: 120px"
                    :options="statusOptions" />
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
      </a-form>
      <div class="toolbar">
        <a-space wrap>
          <a-button type="primary" @click="onCreate">新增账户</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <AccountModal v-model:visible="modalVisible" :account-id="editingId" @saved="onSaved" />

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'accountType'">
          <a-tag :color="colorOf(FINANCE_ACCOUNT_TYPE, record.accountType)">
            {{ labelOf(FINANCE_ACCOUNT_TYPE, record.accountType) }}
          </a-tag>
        </template>
        <template v-if="column.key === 'openingAmount'">
          {{ formatAmount(record.openingAmount) }}
        </template>
        <template v-if="column.key === 'balance'">
          {{ formatAmount(record.balance) }}
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="record.status === '1' ? 'success' : 'default'">
            {{ record.status === '1' ? '启用' : '停用' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'latestFlowTime'">
          {{ formatDateTime(record.latestFlowTime) }}
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onViewFlow(record)">流水</a-button>
          <a-button type="link" size="small" @click="onEdit(record)">修改</a-button>
          <a-button type="link" size="small" @click="onToggleStatus(record)">
            {{ record.status === '1' ? '停用' : '启用' }}
          </a-button>
          <a-button type="link" size="small" danger @click="onDelete(record)">删除</a-button>
        </template>
      </template>
    </a-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { SearchOutlined } from '@ant-design/icons-vue'
import { message, Modal } from 'ant-design-vue'
import dayjs from 'dayjs'
import {
  deleteFinanceAccount,
  pageFinanceAccount,
  updateFinanceAccountStatus,
} from '@/api/finance/account.js'
import { FINANCE_ACCOUNT_TYPE, colorOf, labelOf } from '@/utils/dict.js'
import { formatAmount } from '@/utils/number.js'
import AccountModal from './modules/AccountModal.vue'

const router = useRouter()
const data = ref([])
const loading = ref(false)
const keyword = ref('')
const accountType = ref(undefined)
const status = ref(undefined)
const pagination = ref({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  showTotal: total => `共 ${total} 条`,
})

const accountTypeOptions = FINANCE_ACCOUNT_TYPE.map(item => ({ value: item.value, label: item.label }))
const statusOptions = [
  { value: '1', label: '启用' },
  { value: '0', label: '停用' },
]

const columns = [
  { title: '序号', key: 'index' },
  { title: '账户名称', dataIndex: 'accountName', key: 'accountName' },
  { title: '账户类型', dataIndex: 'accountType', key: 'accountType' },
  { title: '期初余额', dataIndex: 'openingAmount', key: 'openingAmount' },
  { title: '当前余额', dataIndex: 'balance', key: 'balance' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '最近流水时间', dataIndex: 'latestFlowTime', key: 'latestFlowTime' },
  { title: '备注', dataIndex: 'remark', key: 'remark' },
  { title: '操作', key: 'action' },
]

const formatDateTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'

const loadData = () => {
  loading.value = true
  pageFinanceAccount({
    keyword: keyword.value,
    accountType: accountType.value,
    status: status.value,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }).then(res => {
    data.value = res.data.data.records || []
    pagination.value.total = res.data.data.total
  }).catch(err => {
    console.log('财务账户列表加载失败', err)
  }).finally(() => {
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
  accountType.value = undefined
  status.value = undefined
  handleSearch()
}

const modalVisible = ref(false)
const editingId = ref(null)
const onCreate = () => {
  editingId.value = null
  modalVisible.value = true
}
const onEdit = record => {
  editingId.value = record.id
  modalVisible.value = true
}
const onSaved = () => {
  modalVisible.value = false
  loadData()
}

const onViewFlow = record => {
  router.push({ name: 'FinanceFlow', query: { accountId: record.id } })
}

const onToggleStatus = record => {
  const target = record.status === '1' ? '0' : '1'
  updateFinanceAccountStatus(record.id, target).then(() => {
    message.success(target === '1' ? '已启用' : '已停用')
    loadData()
  }).catch(err => {
    console.log('财务账户状态更新失败', err)
  })
}

const onDelete = record => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除账户「${record.accountName}」吗？`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      return deleteFinanceAccount(record.id).then(() => {
        message.success('删除成功')
        loadData()
      }).catch(err => {
        console.log('财务账户删除失败', err)
      })
    },
  })
}

onMounted(loadData)
</script>

<style scoped>
.head {
  margin: 10px 0;
}

.toolbar {
  margin-top: 10px;
}
</style>
