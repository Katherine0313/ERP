<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="菜单名称 / 权限串" allow-clear style="width: 220px" />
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
          <a-button v-perm="'system:menu:add'" type="primary" @click="onCreate(null)">新增菜单</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <MenuModal v-model:visible="modalVisible" :menu-id="editingId" :parent-id="parentId" @saved="onSaved" />

    <a-table :key="tableKey" :dataSource="data" :columns="columns" :loading="loading"
             row-key="id" size="middle" bordered :pagination="false" defaultExpandAllRows>
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'menuType'">
          <a-tag :color="MENU_TYPE_COLORS[record.menuType]">
            {{ MENU_TYPE_LABELS[record.menuType] }}
          </a-tag>
        </template>
        <template v-if="column.key === 'visible'">
          <a-tag :color="record.visible === 1 ? 'blue' : 'default'">
            {{ record.visible === 1 ? '显示' : '隐藏' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="record.status === 1 ? 'success' : 'default'">
            {{ record.status === 1 ? '正常' : '停用' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'action'">
          <a-button v-perm="'system:menu:add'" type="link" size="small" @click="onCreate(record)">新增下级</a-button>
          <a-button v-perm="'system:menu:edit'" type="link" size="small" @click="onEdit(record)">修改</a-button>
          <a-button v-perm="'system:menu:del'" type="link" size="small" danger @click="onDelete(record)">删除</a-button>
        </template>
      </template>
    </a-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import { message, Modal } from 'ant-design-vue'
import { deleteMenu, getMenuTree } from '@/api/system/menu.js'
import MenuModal from './modules/MenuModal.vue'

const MENU_TYPE_LABELS = { M: '目录', C: '菜单', F: '按钮' }
const MENU_TYPE_COLORS = { M: 'blue', C: 'green', F: 'orange' }

const data = ref([])
const loading = ref(false)
const keyword = ref('')
const status = ref(undefined)
const tableKey = ref(0)

const columns = [
  { title: '菜单名称', dataIndex: 'menuName', key: 'menuName' },
  { title: '类型', dataIndex: 'menuType', key: 'menuType' },
  { title: '权限串', dataIndex: 'perms', key: 'perms' },
  { title: '路由路径', dataIndex: 'path', key: 'path' },
  { title: '组件', dataIndex: 'component', key: 'component' },
  { title: '图标', dataIndex: 'icon', key: 'icon' },
  { title: '排序', dataIndex: 'sort', key: 'sort' },
  { title: '可见', dataIndex: 'visible', key: 'visible' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '操作', key: 'action' },
]

const loadData = () => {
  loading.value = true
  getMenuTree({ keyword: keyword.value, status: status.value }).then(res => {
    data.value = res.data.data || []
    tableKey.value += 1
  }).catch(err => {
    message.error('菜单加载失败，请稍后重试')
    console.log('菜单加载失败', err)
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
    content: `确定要删除「${record.menuName}」吗？存在下级节点或已被角色授权时不能删除。`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      return deleteMenu(record.id).then(() => {
        message.success('删除成功')
        loadData()
      }).catch(err => {
        console.log('菜单删除失败', err)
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
