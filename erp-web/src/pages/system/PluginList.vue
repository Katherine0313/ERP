<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="插件名称 / 标识" allow-clear style="width: 220px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="status" placeholder="全部状态" allow-clear style="width: 140px"
                    :options="STATUS_OPTIONS" />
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
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'pluginName'">
          <div class="plugin-name">{{ record.pluginName }}</div>
          <div class="plugin-sub">{{ record.pluginKey }}</div>
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="STATUS_COLORS[record.status]">
            {{ STATUS_LABELS[record.status] || record.status }}
          </a-tag>
        </template>
        <template v-if="column.key === 'installTime'">
          {{ formatDateTime(record.installTime) }}
        </template>
        <template v-if="column.key === 'action'">
          <a-button v-if="record.status !== 'STARTED'" v-perm="'system:plugin:start'" type="link" size="small"
                    @click="onToggleStatus(record, 'STARTED')">启动</a-button>
          <a-button v-if="record.status === 'STARTED'" v-perm="'system:plugin:start'" type="link" size="small"
                    @click="onToggleStatus(record, 'STOPPED')">停止</a-button>
          <a-button v-perm="'system:plugin:uninstall'" type="link" size="small" danger
                    @click="onUninstall(record)">卸载</a-button>
        </template>
      </template>
    </a-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import { message, Modal } from 'ant-design-vue'
import dayjs from 'dayjs'
import { pagePlugin, uninstallPlugin, updatePluginStatus } from '@/api/system/plugin.js'
import { createPagination } from '@/utils/pagination.js'

const STATUS_LABELS = { INSTALLED: '已安装', STARTED: '运行中', STOPPED: '已停止' }
const STATUS_COLORS = { INSTALLED: 'default', STARTED: 'success', STOPPED: 'warning' }
const STATUS_OPTIONS = [
  { value: 'INSTALLED', label: '已安装' },
  { value: 'STARTED', label: '运行中' },
  { value: 'STOPPED', label: '已停止' },
]

const data = ref([])
const loading = ref(false)
const keyword = ref('')
const status = ref(undefined)
const pagination = createPagination()

const columns = [
  { title: '序号', key: 'index' },
  { title: '插件', dataIndex: 'pluginName', key: 'pluginName' },
  { title: '版本', dataIndex: 'version', key: 'version' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '安装时间', dataIndex: 'installTime', key: 'installTime' },
  { title: '备注', dataIndex: 'remark', key: 'remark' },
  { title: '操作', key: 'action' },
]

const formatDateTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'

const loadData = () => {
  loading.value = true
  pagePlugin({
    keyword: keyword.value,
    status: status.value,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }).then(res => {
    data.value = res.data.data.records || []
    pagination.value.total = res.data.data.total
  }).catch(err => {
    message.error('插件列表加载失败，请稍后重试')
    console.log('插件列表加载失败', err)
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
  status.value = undefined
  handleSearch()
}

const onToggleStatus = (record, target) => {
  updatePluginStatus(record.id, target).then(() => {
    message.success(target === 'STARTED' ? '插件已启动' : '插件已停止')
    loadData()
  }).catch(err => {
    console.log('插件状态切换失败', err)
  })
}

const onUninstall = record => {
  Modal.confirm({
    title: '卸载确认',
    content: `确定要卸载插件「${record.pluginName}」吗？`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      return uninstallPlugin(record.id).then(() => {
        message.success('卸载成功')
        loadData()
      }).catch(err => {
        console.log('插件卸载失败', err)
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

.plugin-name {
  font-weight: 500;
}

.plugin-sub {
  color: #999;
  font-size: 12px;
}
</style>
