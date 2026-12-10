<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="角色名称 / 编码" allow-clear style="width: 220px" />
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
          <a-button v-perm="'system:role:add'" type="primary" @click="onCreate">新增角色</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <RoleModal v-model:visible="modalVisible" :role-id="editingId" @saved="onSaved" />
    <RoleMenuModal v-model:visible="menuVisible" :role="menuRole" @saved="onMenuSaved" />

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'roleName'">
          <div class="role-name">{{ record.roleName }}</div>
          <div class="role-sub">{{ record.roleCode }}</div>
        </template>
        <template v-if="column.key === 'dataScope'">
          {{ labelOf(DATA_SCOPES, record.dataScope) }}
        </template>
        <template v-if="column.key === 'priceScope'">
          <span>{{ priceScopeText(record.priceScope) }}</span>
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
          <a-button v-perm="'system:role:edit'" type="link" size="small" @click="onEdit(record)">修改</a-button>
          <a-button v-perm="'system:role:assignMenu'" type="link" size="small" @click="onAssignMenu(record)">分配菜单</a-button>
          <a-button v-if="record.id !== 1" v-perm="'system:role:del'" type="link" size="small" danger
                    @click="onDelete(record)">删除</a-button>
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
import { deleteRole, pageRole } from '@/api/system/role.js'
import { createPagination } from '@/utils/pagination.js'
import RoleModal from './modules/RoleModal.vue'
import RoleMenuModal from './modules/RoleMenuModal.vue'

const DATA_SCOPES = [
  { value: 1, label: '本人' },
  { value: 2, label: '本部门' },
  { value: 3, label: '本部门及下级' },
  { value: 4, label: '全部' },
]
const PRICE_SCOPES = [
  { value: 'PURCHASE', label: '采购价' },
  { value: 'SALE', label: '销售价' },
  { value: 'RETAIL', label: '零售价' },
  { value: 'COST', label: '成本价' },
]

const data = ref([])
const loading = ref(false)
const keyword = ref('')
const status = ref(undefined)
const pagination = createPagination()

const columns = [
  { title: '序号', key: 'index' },
  { title: '角色', dataIndex: 'roleName', key: 'roleName' },
  { title: '数据范围', dataIndex: 'dataScope', key: 'dataScope' },
  { title: '价格屏蔽', dataIndex: 'priceScope', key: 'priceScope' },
  { title: '排序', dataIndex: 'sort', key: 'sort' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime' },
  { title: '操作', key: 'action' },
]

const labelOf = (options, value) => options.find(item => item.value === value)?.label || '-'
const formatDateTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
const priceScopeText = value => {
  if (!value) return '不屏蔽'
  return value.split(',').filter(Boolean).map(item => labelOf(PRICE_SCOPES, item)).join('、') || '不屏蔽'
}

const loadData = () => {
  loading.value = true
  pageRole({
    keyword: keyword.value,
    status: status.value,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }).then(res => {
    data.value = res.data.data.records || []
    pagination.value.total = res.data.data.total
  }).catch(err => {
    message.error('角色列表加载失败，请稍后重试')
    console.log('角色列表加载失败', err)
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

const menuVisible = ref(false)
const menuRole = ref(null)
const onAssignMenu = record => {
  menuRole.value = record
  menuVisible.value = true
}
const onMenuSaved = () => {
  menuVisible.value = false
}

const onDelete = record => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除角色「${record.roleName}」吗？已分配给用户的角色不能删除。`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      return deleteRole(record.id).then(() => {
        message.success('删除成功')
        loadData()
      }).catch(err => {
        console.log('角色删除失败', err)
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

.role-name {
  font-weight: 500;
}

.role-sub {
  color: #999;
  font-size: 12px;
}
</style>
