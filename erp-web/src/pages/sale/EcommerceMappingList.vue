<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-select v-model:value="entityType" allow-clear placeholder="全部类型" style="width: 140px"
                    :options="ENTITY_TYPES" />
        </a-form-item>
        <a-form-item>
          <a-input v-model:value="sourceKey" placeholder="客户ID / 商品ID / SKU编码" allow-clear style="width: 220px" />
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
          <a-button type="primary" @click="onOpenCreate">新增映射</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <!-- 映射列表 -->
    <a-table class="title" :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{column, record, index}">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'entityType'">
          <a-tag>{{ ENTITY_TYPE_MAP[record.entityType] || record.entityType }}</a-tag>
        </template>
        <template v-if="column.key === 'enabled'">
          <a-tag :color="record.enabled ? 'green' : 'default'">{{ record.enabled ? '启用' : '停用' }}</a-tag>
        </template>
        <template v-if="column.key === 'updateTime'">
          {{ formatDateTime(record.updateTime) }}
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onEdit(record)">编辑</a-button>
          <a-button type="link" size="small" danger @click="onDelete(record)">删除</a-button>
        </template>
      </template>
    </a-table>

    <a-modal v-model:visible="modalVisible" :title="title" :confirm-loading="saving" @ok="onSave">
      <a-form :model="form" layout="vertical">
        <a-form-item label="映射类型" required>
          <a-select v-model:value="form.entityType" :options="ENTITY_TYPES" @change="onEntityTypeChange" />
        </a-form-item>
        <a-form-item label="电商侧标识" required>
          <a-input v-model:value="form.sourceKey" placeholder="客户ID / 商品ID / SKU编码" allow-clear />
        </a-form-item>
        <a-form-item label="ERP实体" required>
          <a-select v-model:value="form.erpId" show-search allow-clear :filter-option="false" :loading="optionLoading"
                    :options="entityOptions.map(item => ({ value: item.id, label: item.label }))"
                    placeholder="输入关键字搜索" @search="loadOptions" />
        </a-form-item>
        <a-form-item label="启用">
          <a-switch v-model:checked="form.enabled" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
// 导入消息组件
import { message, Modal } from 'ant-design-vue'
import {
  createMapping,
  deleteMapping,
  listMappingOptions,
  pageMapping,
  updateMapping,
} from '@/api/sale/ecommerce.js'

const ENTITY_TYPES = [
  {
    value: 'CUSTOMER',
    label: '客户'
  },
  {
    value: 'PRODUCT',
    label: '商品'
  },
  {
    value: 'SKU',
    label: 'SKU'
  },
]
const ENTITY_TYPE_MAP = Object.fromEntries(ENTITY_TYPES.map(item => [item.value, item.label]))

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
const entityType = ref(undefined)
const sourceKey = ref('')

// 组装查询参数
const buildQuery = () => ({
  entityType: entityType.value,
  sourceKey: sourceKey.value,
  pageNum: pagination.value.current,
  pageSize: pagination.value.pageSize,
})

// 加载映射数据（带分页参数，只查当前页）
const loadData = () => {
  loading.value = true
  pageMapping(buildQuery())
      .then(res => {
        data.value = res.data.data.records
        pagination.value.total = res.data.data.total
      })
      .catch(err => {
        message.error('网络连接超时，请检查网络后再试')
        console.log('映射列表加载失败', err)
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
  entityType.value = undefined
  sourceKey.value = ''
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
    title: '映射类型',
    dataIndex: 'entityType',
    key: 'entityType',
    width: 100,
    align: 'center'
  },
  {
    title: '电商侧标识',
    dataIndex: 'sourceKey',
    key: 'sourceKey',
    width: 220
  },
  {
    title: 'ERP实体',
    dataIndex: 'erpName',
    key: 'erpName'
  },
  {
    title: 'ERP ID',
    dataIndex: 'erpId',
    key: 'erpId',
    width: 90,
    align: 'center'
  },
  {
    title: '启用',
    dataIndex: 'enabled',
    key: 'enabled',
    width: 80,
    align: 'center'
  },
  {
    title: '更新时间',
    dataIndex: 'updateTime',
    key: 'updateTime',
    width: 165
  },
  {
    title: '操作',
    key: 'action',
    width: 140,
    align: 'center'
  },
]
// 格式化时间戳：ISO → YYYY-MM-DD HH:mm:ss
const formatDateTime = (value) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-')

// ====================== 新增 / 编辑 =====================
const modalVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const form = reactive({
  entityType: 'CUSTOMER',
  sourceKey: '',
  erpId: undefined,
  enabled: true,
})
const title = computed(() => (editingId.value ? '编辑映射' : '新增映射'))

// ERP 实体下拉选项（按关键字搜索）
const entityOptions = ref([])
const optionLoading = ref(false)
const loadOptions = (keyword) => {
  if (!form.entityType) {
    entityOptions.value = []
    return
  }
  optionLoading.value = true
  listMappingOptions({ entityType: form.entityType, keyword })
      .then(res => {
        entityOptions.value = res.data.data || []
      })
      .finally(() => {
        optionLoading.value = false
      })
}
const onEntityTypeChange = () => {
  form.erpId = undefined
  loadOptions()
}
const onOpenCreate = () => {
  editingId.value = null
  form.entityType = 'CUSTOMER'
  form.sourceKey = ''
  form.erpId = undefined
  form.enabled = true
  modalVisible.value = true
  loadOptions()
}
const onEdit = (record) => {
  editingId.value = record.id
  form.entityType = record.entityType
  form.sourceKey = record.sourceKey
  form.erpId = record.erpId
  form.enabled = record.enabled
  modalVisible.value = true
  loadOptions()
}
const onSave = () => {
  if (!form.entityType || !form.sourceKey?.trim() || !form.erpId) {
    message.warning('请完整填写映射类型、电商标识和 ERP 实体')
    return
  }
  saving.value = true
  const payload = {
    entityType: form.entityType,
    sourceKey: form.sourceKey.trim(),
    erpId: form.erpId,
    enabled: form.enabled,
  }
  const request = editingId.value
      ? updateMapping(editingId.value, payload)
      : createMapping(payload)
  request
      .then(() => {
        message.success(editingId.value ? '映射已更新' : '映射已新增')
        modalVisible.value = false
        loadData()
      })
      .catch(err => {
        message.error('保存失败')
        console.log('映射保存失败', err)
      })
      .finally(() => {
        saving.value = false
      })
}
const onDelete = (record) => {
  Modal.confirm({
    title: '删除确认',
    content: `确定删除映射「${record.sourceKey}」吗？删除后相关电商订单将进入待映射状态。`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      deleteMapping(record.id)
          .then(() => {
            message.success('删除成功')
            loadData()
          })
          .catch(err => {
            message.error('删除失败')
            console.log('映射删除失败', err)
          })
    },
  })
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
</style>
