<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="账号 / 姓名 / 手机号" allow-clear style="width: 220px" />
        </a-form-item>
        <a-form-item>
          <a-tree-select v-model:value="deptId" :tree-data="deptOptions" placeholder="全部部门" allow-clear
                         tree-default-expand-all style="width: 180px" />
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
          <a-button v-perm="'system:user:add'" type="primary" @click="onCreate">新增用户</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <UserModal v-model:visible="modalVisible" :user-id="editingId" @saved="onSaved" />
    <ResetPwdModal v-model:visible="pwdVisible" :user="pwdUser" @saved="onPwdSaved" />

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'username'">
          <div class="user-name">{{ record.username }}</div>
          <div v-if="record.name" class="user-sub">{{ record.name }}</div>
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="record.status === 1 ? 'success' : 'default'">
            {{ record.status === 1 ? '正常' : '停用' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'lastLoginTime'">
          {{ formatDateTime(record.lastLoginTime) }}
        </template>
        <template v-if="column.key === 'action'">
          <a-button v-perm="'system:user:edit'" type="link" size="small" @click="onEdit(record)">修改</a-button>
          <a-button v-perm="'system:user:resetPwd'" type="link" size="small" @click="onResetPwd(record)">重置密码</a-button>
          <a-button v-perm="'system:user:edit'" type="link" size="small" @click="onToggleStatus(record)">
            {{ record.status === 1 ? '停用' : '启用' }}
          </a-button>
          <a-button v-perm="'system:user:del'" type="link" size="small" danger @click="onDelete(record)">删除</a-button>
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
import { deleteUser, pageUser, updateUserStatus } from '@/api/system/user.js'
import { getDeptTree } from '@/api/system/dept.js'
import { createPagination } from '@/utils/pagination.js'
import UserModal from './modules/UserModal.vue'
import ResetPwdModal from './modules/ResetPwdModal.vue'

const data = ref([])
const loading = ref(false)
const keyword = ref('')
const deptId = ref(undefined)
const status = ref(undefined)
const deptOptions = ref([])
const pagination = createPagination()

const columns = [
  { title: '序号', key: 'index' },
  { title: '账号', dataIndex: 'username', key: 'username' },
  { title: '所属部门', dataIndex: 'deptName', key: 'deptName' },
  { title: '手机号', dataIndex: 'phone', key: 'phone' },
  { title: '邮箱', dataIndex: 'email', key: 'email' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '最后登录', dataIndex: 'lastLoginTime', key: 'lastLoginTime' },
  { title: '操作', key: 'action' },
]

const formatDateTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'

const buildDeptOptions = nodes => (nodes || []).map(node => ({
  value: node.id,
  title: node.deptName,
  children: buildDeptOptions(node.children),
}))

const loadDeptOptions = () => {
  getDeptTree({}).then(res => {
    deptOptions.value = buildDeptOptions(res.data.data)
  }).catch(err => {
    console.log('部门下拉加载失败', err)
  })
}

const loadData = () => {
  loading.value = true
  pageUser({
    keyword: keyword.value,
    deptId: deptId.value,
    status: status.value,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }).then(res => {
    data.value = res.data.data.records || []
    pagination.value.total = res.data.data.total
  }).catch(err => {
    message.error('用户列表加载失败，请稍后重试')
    console.log('用户列表加载失败', err)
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
  deptId.value = undefined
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

const pwdVisible = ref(false)
const pwdUser = ref(null)
const onResetPwd = record => {
  pwdUser.value = record
  pwdVisible.value = true
}
const onPwdSaved = () => {
  pwdVisible.value = false
}

const onToggleStatus = record => {
  const target = record.status === 1 ? 0 : 1
  updateUserStatus(record.id, target).then(() => {
    message.success(target === 1 ? '已启用' : '已停用')
    loadData()
  }).catch(err => {
    console.log('用户状态更新失败', err)
  })
}

const onDelete = record => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除用户「${record.username}」吗？删除后该账号将无法登录。`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      return deleteUser(record.id).then(() => {
        message.success('删除成功')
        loadData()
      }).catch(err => {
        console.log('用户删除失败', err)
      })
    },
  })
}

onMounted(() => {
  loadDeptOptions()
  loadData()
})
</script>

<style scoped>
.head {
  margin: 10px 0;
}

.toolbar {
  margin-top: 10px;
}

.user-name {
  font-weight: 500;
}

.user-sub {
  color: #999;
  font-size: 12px;
}
</style>
