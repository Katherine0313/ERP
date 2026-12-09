<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="类别名称" allow-clear style="width: 200px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="direction" placeholder="全部方向" allow-clear style="width: 120px"
                    :options="directionOptions" />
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
          <a-button type="primary" @click="onCreate">新增类别</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <InoutItemModal v-model:visible="modalVisible" :item-id="editingId" @saved="onSaved" />

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'direction'">
          <a-tag :color="(FINANCE_DIRECTION[record.direction] || {}).color || 'default'">
            {{ (FINANCE_DIRECTION[record.direction] || {}).text || '-' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="record.status === '1' ? 'success' : 'default'">
            {{ record.status === '1' ? '启用' : '停用' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'action'">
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
import { SearchOutlined } from '@ant-design/icons-vue'
import { message, Modal } from 'ant-design-vue'
import {
  deleteFinanceInoutItem,
  pageFinanceInoutItem,
  updateFinanceInoutItemStatus,
} from '@/api/finance/inout-item.js'
import { FINANCE_DIRECTION } from '@/utils/dict.js'
import InoutItemModal from './modules/InoutItemModal.vue'

const data = ref([])
const loading = ref(false)
const keyword = ref('')
const direction = ref(undefined)
const status = ref(undefined)
const pagination = ref({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  showTotal: total => `共 ${total} 条`,
})

const directionOptions = Object.keys(FINANCE_DIRECTION).map(value => ({
  value,
  label: FINANCE_DIRECTION[value].text,
}))
const statusOptions = [
  { value: '1', label: '启用' },
  { value: '0', label: '停用' },
]
const columns = [
  { title: '序号', key: 'index' },
  { title: '类别名称', dataIndex: 'name', key: 'name' },
  { title: '收支方向', dataIndex: 'direction', key: 'direction' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '备注', dataIndex: 'remark', key: 'remark' },
  { title: '操作', key: 'action' },
]

const loadData = () => {
  loading.value = true
  pageFinanceInoutItem({
    keyword: keyword.value,
    direction: direction.value,
    status: status.value,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }).then(res => {
    data.value = res.data.data.records || []
    pagination.value.total = res.data.data.total
  }).catch(err => {
    console.log('收支类别列表加载失败', err)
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
  direction.value = undefined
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

const onToggleStatus = record => {
  const target = record.status === '1' ? '0' : '1'
  updateFinanceInoutItemStatus(record.id, target).then(() => {
    message.success(target === '1' ? '已启用' : '已停用')
    loadData()
  }).catch(err => {
    console.log('收支类别状态更新失败', err)
  })
}

const onDelete = record => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除类别「${record.name}」吗？`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      return deleteFinanceInoutItem(record.id).then(() => {
        message.success('删除成功')
        loadData()
      }).catch(err => {
        console.log('收支类别删除失败', err)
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
