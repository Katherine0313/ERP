<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="姓名 / 手机号 / 邮箱" allow-clear style="width: 240px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="enabled" placeholder="全部状态" allow-clear style="width: 120px"
                    :options="[{ value: true, label: '启用' }, { value: false, label: '停用' }]" />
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
          <a-button type="primary" @click="onCreate">新增销售员</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <SalerModal v-model:visible="modalVisible" :saler-id="editingId" @saved="onSaved" />

    <!-- 销售员列表 -->
    <a-table class="title" :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{column, record, index}">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'name'">
          <span class="saler-name">{{ record.name }}</span>
        </template>
        <template v-if="column.key === 'enabled'">
          <a-tag :color="record.enabled ? 'success' : 'default'">
            {{ record.enabled ? '启用' : '停用' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'createTime'">
          {{ formatDateTime(record.createTime) }}
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onEdit(record)">修改</a-button>
          <a-button type="link" size="small" @click="onToggleStatus(record)">
            {{ record.enabled ? '停用' : '启用' }}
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
import dayjs from 'dayjs'
// 导入消息组件
import { message, Modal } from 'ant-design-vue'
import { deleteSaler, pageSaler, updateSalerStatus } from '@/api/basic/saler.js'
import SalerModal from './modules/SalerModal.vue'

const data = ref([])
const loading = ref(false)
// 分页状态（后端真分页：每次只请求当前页）
const pagination = ref({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  showTotal: (total) => `共 ${total} 条`,
})
// 查询条件
const keyword = ref('')
const enabled = ref(undefined)

// 组装查询参数
const buildQuery = () => ({
  keyword: keyword.value,
  enabled: enabled.value,
  pageNum: pagination.value.current,
  pageSize: pagination.value.pageSize,
})

// 加载销售员数据（带分页参数，只查当前页）
const loadData = () => {
  loading.value = true
  pageSaler(buildQuery())
      .then(res => {
        data.value = res.data.data.records
        pagination.value.total = res.data.data.total
      })
      .catch(err => {
        message.error('网络连接超时，请检查网络后再试')
        console.log('销售员列表加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
}

// 分页/每页条数变化时重新请求当前页
const handleTableChange = (pag) => {
  pagination.value.current = pag.current
  pagination.value.pageSize = pag.pageSize
  loadData()
}

// 搜索事件：重置回第一页再查
const handleSearch = () => {
  pagination.value.current = 1
  loadData()
}
// 重置事件：清空查询条件并回到第一页
const handleReset = () => {
  keyword.value = ''
  enabled.value = undefined
  handleSearch()
}

const columns = [
  {
    title: '序号',
    key: 'index',
    width: 60,
    align: 'center'
  },
  {
    title: '姓名',
    dataIndex: 'name',
    key: 'name',
    width: 160
  },
  {
    title: '手机号',
    dataIndex: 'mobile',
    key: 'mobile',
    width: 140
  },
  {
    title: '电子邮箱',
    dataIndex: 'email',
    key: 'email',
    width: 200
  },
  {
    title: '排序',
    dataIndex: 'sort',
    key: 'sort',
    width: 80,
    align: 'center'
  },
  {
    title: '状态',
    dataIndex: 'enabled',
    key: 'enabled',
    width: 90,
    align: 'center'
  },
  {
    title: '备注',
    dataIndex: 'remark',
    key: 'remark'
  },
  {
    title: '创建时间',
    dataIndex: 'createTime',
    key: 'createTime',
    width: 170
  },
  {
    title: '操作',
    key: 'action',
    width: 190,
    align: 'center'
  },
]

// ====================== 新增 / 修改弹窗 =====================
const modalVisible = ref(false)
const editingId = ref(null)
const onCreate = () => {
  editingId.value = null
  modalVisible.value = true
}
const onEdit = (record) => {
  editingId.value = record.id
  modalVisible.value = true
}
const onSaved = () => {
  modalVisible.value = false
  loadData()
}

// ====================== 单条操作 =====================
const onToggleStatus = (record) => {
  const target = !record.enabled
  updateSalerStatus(record.id, target)
      .then(() => {
        message.success(target ? '已启用' : '已停用')
        loadData()
      })
      .catch(err => {
        message.error('状态更新失败')
        console.log('销售员状态更新失败', err)
      })
}

const handleDelete = (record) => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除销售员「${record.name}」吗？（软删除，可在数据库恢复）`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      deleteSaler(record.id)
          .then(() => {
            message.success('删除成功')
            loadData()
          })
          .catch(err => {
            message.error('删除失败')
            console.log('销售员删除失败', err)
          })
    },
  })
}

// 格式化时间戳：ISO → YYYY-MM-DD HH:mm:ss
const formatDateTime = (value) => {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

onMounted(() => {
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

/*表头*/
.title {
  border-radius: 15px;
  /* 不能再用 overflow:hidden：表格需要横向滚动，裁剪会挡住滚动区 */
  overflow: visible;
}

.title :deep(.ant-table-container) {
  border-radius: 15px;
  overflow: hidden;
}

/*行元素*/
.title :deep(.ant-table-tbody > tr > td) {
  font-size: 14px;
  text-align: center;
}

/* 操作列 - 防止按钮换行叠加 */
.title :deep(.ant-table-tbody > tr > td:last-child) {
  white-space: nowrap;
}

.saler-name {
  font-weight: 500;
}
</style>
