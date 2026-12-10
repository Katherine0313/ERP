<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="账号 / 操作人 / 模块" allow-clear style="width: 220px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="status" placeholder="全部结果" allow-clear style="width: 120px"
                    :options="[{ value: 0, label: '成功' }, { value: 1, label: '失败' }]" />
        </a-form-item>
        <a-form-item>
          <a-range-picker v-model:value="dateRange" style="width: 240px" />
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
    </div>

    <a-tabs v-model:activeKey="activeTab" @change="onTabChange">
      <a-tab-pane key="operation" tab="操作日志">
        <a-table :dataSource="operationData" :columns="operationColumns" :loading="operationLoading"
                 :pagination="operationPagination" row-key="id" size="middle" bordered
                 @change="handleOperationTableChange">
          <template #bodyCell="{ column, record, index }">
            <template v-if="column.key === 'index'">
              {{ (operationPagination.current - 1) * operationPagination.pageSize + index + 1 }}
            </template>
            <template v-if="column.key === 'status'">
              <a-tag :color="record.status === 0 ? 'success' : 'error'">
                {{ record.status === 0 ? '成功' : '失败' }}
              </a-tag>
            </template>
            <template v-if="column.key === 'durationMs'">
              {{ record.durationMs == null ? '-' : record.durationMs + ' ms' }}
            </template>
            <template v-if="column.key === 'createTime'">
              {{ formatDateTime(record.createTime) }}
            </template>
            <template v-if="column.key === 'errorMsg'">
              <span :title="record.errorMsg">{{ record.errorMsg || '-' }}</span>
            </template>
          </template>
        </a-table>
      </a-tab-pane>
      <a-tab-pane key="login" tab="登录日志">
        <a-table :dataSource="loginData" :columns="loginColumns" :loading="loginLoading"
                 :pagination="loginPagination" row-key="id" size="middle" bordered
                 @change="handleLoginTableChange">
          <template #bodyCell="{ column, record, index }">
            <template v-if="column.key === 'index'">
              {{ (loginPagination.current - 1) * loginPagination.pageSize + index + 1 }}
            </template>
            <template v-if="column.key === 'status'">
              <a-tag :color="record.status === 0 ? 'success' : 'error'">
                {{ record.status === 0 ? '成功' : '失败' }}
              </a-tag>
            </template>
            <template v-if="column.key === 'loginTime'">
              {{ formatDateTime(record.loginTime) }}
            </template>
          </template>
        </a-table>
      </a-tab-pane>
    </a-tabs>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import { pageLoginLog, pageOperationLog } from '@/api/system/log.js'
import { createPagination } from '@/utils/pagination.js'

const activeTab = ref('operation')
const keyword = ref('')
const status = ref(undefined)
const dateRange = ref()

const operationData = ref([])
const operationLoading = ref(false)
const operationPagination = createPagination()

const loginData = ref([])
const loginLoading = ref(false)
const loginPagination = createPagination()

const operationColumns = [
  { title: '序号', key: 'index' },
  { title: '模块', dataIndex: 'module', key: 'module' },
  { title: '操作', dataIndex: 'action', key: 'action' },
  { title: '单号', dataIndex: 'bizNo', key: 'bizNo' },
  { title: '操作人', dataIndex: 'operatorName', key: 'operatorName' },
  { title: 'IP', dataIndex: 'ip', key: 'ip' },
  { title: '耗时', dataIndex: 'durationMs', key: 'durationMs' },
  { title: '结果', dataIndex: 'status', key: 'status' },
  { title: '失败原因', dataIndex: 'errorMsg', key: 'errorMsg' },
  { title: '操作时间', dataIndex: 'createTime', key: 'createTime' },
]

const loginColumns = [
  { title: '序号', key: 'index' },
  { title: '账号', dataIndex: 'username', key: 'username' },
  { title: '类型', dataIndex: 'loginType', key: 'loginType' },
  { title: 'IP', dataIndex: 'ip', key: 'ip' },
  { title: '结果', dataIndex: 'status', key: 'status' },
  { title: '说明', dataIndex: 'msg', key: 'msg' },
  { title: '登录时间', dataIndex: 'loginTime', key: 'loginTime' },
]

const formatDateTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'

const buildQuery = (pagination) => {
  const [start, end] = dateRange.value || []
  return {
    keyword: keyword.value,
    status: status.value,
    startDate: start ? start.format('YYYY-MM-DD') : undefined,
    endDate: end ? end.format('YYYY-MM-DD') : undefined,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }
}

const loadOperation = () => {
  operationLoading.value = true
  pageOperationLog(buildQuery(operationPagination)).then(res => {
    operationData.value = res.data.data.records || []
    operationPagination.value.total = res.data.data.total
  }).catch(err => {
    message.error('操作日志加载失败，请稍后重试')
    console.log('操作日志加载失败', err)
  }).finally(() => {
    operationLoading.value = false
  })
}

const loadLogin = () => {
  loginLoading.value = true
  pageLoginLog(buildQuery(loginPagination)).then(res => {
    loginData.value = res.data.data.records || []
    loginPagination.value.total = res.data.data.total
  }).catch(err => {
    message.error('登录日志加载失败，请稍后重试')
    console.log('登录日志加载失败', err)
  }).finally(() => {
    loginLoading.value = false
  })
}

const handleOperationTableChange = pag => {
  operationPagination.value.current = pag.current
  operationPagination.value.pageSize = pag.pageSize
  loadOperation()
}

const handleLoginTableChange = pag => {
  loginPagination.value.current = pag.current
  loginPagination.value.pageSize = pag.pageSize
  loadLogin()
}

const handleSearch = () => {
  operationPagination.value.current = 1
  loginPagination.value.current = 1
  if (activeTab.value === 'operation') {
    loadOperation()
  } else {
    loadLogin()
  }
}

const handleReset = () => {
  keyword.value = ''
  status.value = undefined
  dateRange.value = undefined
  handleSearch()
}

const onTabChange = key => {
  if (key === 'operation') {
    loadOperation()
  } else {
    loadLogin()
  }
}

onMounted(loadOperation)
</script>

<style scoped>
.head {
  margin: 10px 0;
}
</style>
