<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="部门名称 / 编码" allow-clear style="width: 220px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="status" placeholder="全部状态" allow-clear style="width: 120px"
                    :options="[{ value: 1, label: '正常' }, { value: 0, label: '停用' }]" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="loadData">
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
          <a-button v-perm="'system:dept:add'" type="primary" @click="onCreate(null)">新增部门</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <DeptModal v-model:visible="modalVisible" :dept-id="editingId" :parent-id="parentId" @saved="onSaved" />

    <a-table :key="tableKey" :dataSource="data" :columns="columns" :loading="loading"
             row-key="id" size="middle" bordered :pagination="false" defaultExpandAllRows>
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'deptName'">
          <span class="dept-name">{{ record.deptName }}</span>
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
          <a-button v-perm="'system:dept:add'" type="link" size="small" @click="onCreate(record)">新增下级</a-button>
          <a-button v-perm="'system:dept:edit'" type="link" size="small" @click="onEdit(record)">修改</a-button>
          <a-button v-perm="'system:dept:del'" type="link" size="small" danger @click="onDelete(record)">删除</a-button>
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
import { deleteDept, getDeptTree } from '@/api/system/dept.js'
import DeptModal from './modules/DeptModal.vue'

const data = ref([])
const loading = ref(false)
const keyword = ref('')
const status = ref(undefined)
const tableKey = ref(0)

const columns = [
  { title: '部门名称', dataIndex: 'deptName', key: 'deptName' },
  { title: '部门编码', dataIndex: 'deptCode', key: 'deptCode' },
  { title: '负责人', dataIndex: 'leader', key: 'leader' },
  { title: '联系电话', dataIndex: 'phone', key: 'phone' },
  { title: '排序', dataIndex: 'sort', key: 'sort' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime' },
  { title: '操作', key: 'action' },
]

const formatDateTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'

const loadData = () => {
  loading.value = true
  getDeptTree({ keyword: keyword.value, status: status.value }).then(res => {
    data.value = res.data.data || []
    // defaultExpandAllRows 只在首次渲染生效，重新加载后换 key 强制展开
    tableKey.value += 1
  }).catch(err => {
    message.error('部门列表加载失败，请稍后重试')
    console.log('部门列表加载失败', err)
  }).finally(() => {
    loading.value = false
  })
}

const handleReset = () => {
  keyword.value = ''
  status.value = undefined
  loadData()
}

const modalVisible = ref(false)
const editingId = ref(null)
const parentId = ref(0)
const onCreate = record => {
  editingId.value = null
  parentId.value = record ? record.id : 0
  modalVisible.value = true
}
const onEdit = record => {
  editingId.value = record.id
  parentId.value = 0
  modalVisible.value = true
}
const onSaved = () => {
  modalVisible.value = false
  loadData()
}

const onDelete = record => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除部门「${record.deptName}」吗？存在下级部门或用户时不能删除。`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      return deleteDept(record.id).then(() => {
        message.success('删除成功')
        loadData()
      }).catch(err => {
        console.log('部门删除失败', err)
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

.dept-name {
  font-weight: 500;
}
</style>
