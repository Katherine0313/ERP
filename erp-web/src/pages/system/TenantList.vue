<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="租户名称 / 编码 / 联系人" allow-clear style="width: 220px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="status" placeholder="全部状态" allow-clear style="width: 120px"
                    :options="[{ value: 1, label: '正常' }, { value: 0, label: '停用' }]" />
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
          <a-button v-perm="'system:tenant:add'" type="primary" @click="onCreate">新增租户</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <TenantModal v-model:visible="modalVisible" :tenant-id="editingId" @saved="onSaved" />

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'userLimit'">
          {{ record.userLimit === 0 ? '不限' : record.userLimit }}
        </template>
        <template v-if="column.key === 'expireTime'">
          {{ formatDateTime(record.expireTime) }}
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="record.status === 1 ? 'success' : 'default'">
            {{ record.status === 1 ? '正常' : '停用' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'createTime'">
          {{ formatDateTime(record.createTime) }}
        </template>
        <template v-if="column.key === 'action'">
          <a-button v-perm="'system:tenant:edit'" type="link" size="small" @click="onEdit(record)">修改</a-button>
          <a-button v-perm="'system:tenant:del'" type="link" size="small" danger @click="onDelete(record)">删除</a-button>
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
import { deleteTenant, pageTenant } from '@/api/system/tenant.js'
import { createPagination } from '@/utils/pagination.js'
import TenantModal from './modules/TenantModal.vue'

const data = ref([])
const loading = ref(false)
const keyword = ref('')
const status = ref(undefined)
const pagination = createPagination()

const columns = [
  { title: '序号', key: 'index' },
  { title: '租户编码', dataIndex: 'tenantCode', key: 'tenantCode' },
  { title: '租户名称', dataIndex: 'tenantName', key: 'tenantName' },
  { title: '联系人', dataIndex: 'contactName', key: 'contactName' },
  { title: '联系电话', dataIndex: 'contactPhone', key: 'contactPhone' },
  { title: '用户上限', dataIndex: 'userLimit', key: 'userLimit' },
  { title: '到期时间', dataIndex: 'expireTime', key: 'expireTime' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime' },
  { title: '操作', key: 'action' },
]

const formatDateTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'

const loadData = () => {
  loading.value = true
  pageTenant({
    keyword: keyword.value,
    status: status.value,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }).then(res => {
    data.value = res.data.data.records || []
    pagination.value.total = res.data.data.total
  }).catch(err => {
    message.error('租户列表加载失败，请稍后重试')
    console.log('租户列表加载失败', err)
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

const onDelete = record => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除租户「${record.tenantName}」吗？`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      return deleteTenant(record.id).then(() => {
        message.success('删除成功')
        loadData()
      }).catch(err => {
        console.log('租户删除失败', err)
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
