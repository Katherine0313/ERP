﻿<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="名称 / 编号 / 公司全称 / 联系人 / 手机号" allow-clear
                   style="width: 260px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="customerType" placeholder="全部类型" allow-clear style="width: 130px"
                    :options="CUSTOMER_TYPE.map(item => ({ value: item.value, label: item.label }))" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="customerCategory" placeholder="全部分类" allow-clear style="width: 130px"
                    :options="CUSTOMER_CATEGORY.map(item => ({ value: item.value, label: item.label }))" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="customerLevel" placeholder="全部等级" allow-clear style="width: 120px"
                    :options="CUSTOMER_LEVEL.map(item => ({ value: item.value, label: item.label }))" />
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
          <a-button type="primary" @click="onCreate">新增客户</a-button>
          <a-button danger :disabled="selectedRowKeys.length === 0" @click="onBatchDelete">批量删除</a-button>
          <a-button @click="onBatchStatus(true)">启用</a-button>
          <a-button @click="onBatchStatus(false)">停用</a-button>
          <a-button @click="importVisible = true">导入</a-button>
          <a-button @click="onExport">导出 Excel</a-button>
          <a-popover trigger="click" placement="bottomRight">
            <template #content>
              <div class="column-setting">
                <div class="column-setting-title">显示的列</div>
                <a-checkbox-group v-model:value="visibleColumnKeys"
                                  :options="allColumns.map(item => ({ label: item.title, value: item.key }))"
                                  @change="onColumnChange" />
              </div>
            </template>
            <a-button>列设置 ▾</a-button>
          </a-popover>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <CustomerModal v-model:visible="modalVisible" :customer-id="editingId" @saved="onSaved" />
    <CustomerImportModal v-model:visible="importVisible" @imported="onImported" />
    <CustomerChannelModal v-model:visible="channelVisible" :customer-id="channelCustomerId"
                          :customer-name="channelCustomerName" />

    <!-- 客户列表 -->
    <a-table class="title" :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             :row-selection="rowSelection" row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{column, record, index}">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'name'">
          <div class="customer-name">{{ record.name }}</div>
          <div v-if="record.customerType === '1' && record.companyName" class="customer-sub">
            {{ record.companyName }}
          </div>
        </template>
        <template v-if="column.key === 'customerType'">
          <a-tag :color="colorOf(CUSTOMER_TYPE, record.customerType)">
            {{ labelOf(CUSTOMER_TYPE, record.customerType) }}
          </a-tag>
        </template>
        <template v-if="column.key === 'customerCategory'">
          <a-tag :color="colorOf(CUSTOMER_CATEGORY, record.customerCategory)">
            {{ labelOf(CUSTOMER_CATEGORY, record.customerCategory) }}
          </a-tag>
        </template>
        <template v-if="column.key === 'beginNeedGet'">
          {{ formatAmount(record.beginNeedGet) }}
        </template>
        <template v-if="column.key === 'taxRate'">
          {{ formatTaxRate(record.taxRate) }}
        </template>
        <template v-if="column.key === 'enabled'">
          <a-tag :color="record.enabled ? 'success' : 'default'">
            {{ record.enabled ? '启用' : '停用' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onEdit(record)">修改</a-button>
          <a-button type="link" size="small" @click="onChannel(record)">渠道</a-button>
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
import { computed, onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
// 导入消息组件
import { message, Modal } from 'ant-design-vue'
import {
  batchCustomerStatus,
  deleteCustomer,
  exportCustomer,
  pageCustomer,
  updateCustomerStatus,
} from '@/api/basic/customer.js'
import { CUSTOMER_CATEGORY, CUSTOMER_LEVEL, CUSTOMER_TYPE, colorOf, labelOf } from '@/utils/dict.js'
import { formatAmount, formatTaxRate } from '@/utils/number.js'
import CustomerModal from './modules/CustomerModal.vue'
import CustomerImportModal from './modules/CustomerImportModal.vue'
import CustomerChannelModal from './modules/CustomerChannelModal.vue'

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
const customerType = ref(undefined)
const customerCategory = ref(undefined)
const customerLevel = ref(undefined)
const enabled = ref(undefined)

// 组装查询参数：导出时不带分页
const buildQuery = (withPage = true) => {
  const params = {
    keyword: keyword.value,
    customerType: customerType.value,
    customerCategory: customerCategory.value,
    customerLevel: customerLevel.value,
    enabled: enabled.value,
  }
  if (withPage) {
    params.pageNum = pagination.value.current
    params.pageSize = pagination.value.pageSize
  }
  return params
}

// 加载客户数据（带分页参数，只查当前页）
const loadData = () => {
  loading.value = true
  pageCustomer(buildQuery())
      .then(res => {
        data.value = res.data.data.records
        pagination.value.total = res.data.data.total
      })
      .catch(err => {
        message.error('网络连接超时，请检查网络后再试')
        console.log('客户列表加载失败', err)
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
  customerType.value = undefined
  customerCategory.value = undefined
  customerLevel.value = undefined
  enabled.value = undefined
  handleSearch()
}

// 可勾选的全部数据列（序号列固定在最前，操作列固定在最后）
const allColumns = [
  {
    title: '客户名称',
    key: 'name',
    width: 200
  },
  {
    title: '客户编号',
    dataIndex: 'customerNo',
    key: 'customerNo',
    width: 130
  },
  {
    title: '客户类型',
    dataIndex: 'customerType',
    key: 'customerType',
    width: 100,
    align: 'center'
  },
  {
    title: '客户分类',
    dataIndex: 'customerCategory',
    key: 'customerCategory',
    width: 110,
    align: 'center'
  },
  {
    title: '客户等级',
    dataIndex: 'customerLevel',
    key: 'customerLevel',
    width: 90,
    align: 'center'
  },
  {
    title: '联系人',
    dataIndex: 'contacts',
    key: 'contacts',
    width: 100
  },
  {
    title: '手机号码',
    dataIndex: 'mobile',
    key: 'mobile',
    width: 130
  },
  {
    title: '联系电话',
    dataIndex: 'phone',
    key: 'phone',
    width: 130
  },
  {
    title: '电子邮箱',
    dataIndex: 'email',
    key: 'email',
    width: 180
  },
  {
    title: '期初应收',
    dataIndex: 'beginNeedGet',
    key: 'beginNeedGet',
    width: 120,
    align: 'right'
  },
  {
    title: '税率',
    dataIndex: 'taxRate',
    key: 'taxRate',
    width: 90,
    align: 'right'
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
]
const allColumnKeys = allColumns.map(item => item.key)

// 列设置：勾选要显示的列，选择结果持久化到 localStorage
const COLUMN_STORAGE_KEY = 'basic_customer_columns'
const visibleColumnKeys = ref([...allColumnKeys])
const loadColumnSetting = () => {
  const saved = localStorage.getItem(COLUMN_STORAGE_KEY)
  if (!saved) return
  try {
    const keys = JSON.parse(saved)
    if (Array.isArray(keys) && keys.length > 0) {
      visibleColumnKeys.value = keys.filter(key => allColumnKeys.includes(key))
    }
  } catch (error) {
    // 配置损坏时忽略，用默认列
  }
}
const onColumnChange = (checkedKeys) => {
  visibleColumnKeys.value = checkedKeys
  localStorage.setItem(COLUMN_STORAGE_KEY, JSON.stringify(checkedKeys))
}
const columns = computed(() => {
  const chosen = allColumns.filter(item => visibleColumnKeys.value.includes(item.key))
  return [
    {
      title: '序号',
      key: 'index',
      width: 60,
      align: 'center'
    },
    ...chosen,
    {
      title: '操作',
      key: 'action',
      width: 230,
      align: 'center'
    },
  ]
})

// ====================== 勾选 =====================
const selectedRowKeys = ref([])
const rowSelection = {
  selectedRowKeys,
  onChange(keys) {
    selectedRowKeys.value = keys
  },
}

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
  selectedRowKeys.value = []
  loadData()
}

// ====================== 渠道账号 =====================
const channelVisible = ref(false)
const channelCustomerId = ref(null)
const channelCustomerName = ref('')
const onChannel = (record) => {
  channelCustomerId.value = record.id
  channelCustomerName.value = record.name
  channelVisible.value = true
}

// ====================== 导入 =====================
const importVisible = ref(false)
const onImported = () => {
  selectedRowKeys.value = []
  loadData()
}

// ====================== 批量操作 =====================
const requireSelection = () => {
  if (selectedRowKeys.value.length === 0) {
    message.warning('请先选择客户')
    return false
  }
  return true
}
const onBatchStatus = (target) => {
  if (!requireSelection()) return
  const count = selectedRowKeys.value.length
  batchCustomerStatus([...selectedRowKeys.value], target)
      .then(() => {
        message.success(target ? `已启用 ${count} 个客户` : `已停用 ${count} 个客户`)
        selectedRowKeys.value = []
        loadData()
      })
      .catch(err => {
        message.error('批量操作失败')
        console.log('客户批量状态更新失败', err)
      })
}
const onBatchDelete = () => {
  if (!requireSelection()) return
  const count = selectedRowKeys.value.length
  Modal.confirm({
    title: '批量删除确认',
    content: `确定要删除选中的 ${count} 个客户吗？`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      Promise.all(selectedRowKeys.value.map(id => deleteCustomer(id)))
          .then(() => {
            selectedRowKeys.value = []
            message.success(`已删除 ${count} 个客户`)
            loadData()
          })
          .catch(err => {
            message.error('批量删除失败')
            console.log('客户批量删除失败', err)
          })
    },
  })
}

// ====================== 单条操作 =====================
const onToggleStatus = (record) => {
  const target = !record.enabled
  updateCustomerStatus(record.id, target)
      .then(() => {
        message.success(target ? '已启用' : '已停用')
        loadData()
      })
      .catch(err => {
        message.error('状态更新失败')
        console.log('客户状态更新失败', err)
      })
}
const onDelete = (record) => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除客户「${record.name}」吗？`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      deleteCustomer(record.id)
          .then(() => {
            message.success('删除成功')
            loadData()
          })
          .catch(err => {
            message.error('删除失败')
            console.log('客户删除失败', err)
          })
    },
  })
}

// 导出
const onExport = () => {
  exportCustomer(buildQuery(false))
      .then(res => {
        const blob = new Blob([res.data], {
          type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
        })
        const url = URL.createObjectURL(blob)
        const link = document.createElement('a')
        link.href = url
        link.download = '客户信息.xlsx'
        document.body.appendChild(link)
        link.click()
        document.body.removeChild(link)
        URL.revokeObjectURL(url)
        message.success('导出成功')
      })
      .catch(err => {
        message.error('导出失败')
        console.log('客户导出失败', err)
      })
}

onMounted(() => {
  loadColumnSetting()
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

.customer-name {
  font-weight: 500;
}

.customer-sub {
  color: #999;
  font-size: 12px;
}

.column-setting-title {
  font-weight: 500;
  margin-bottom: 8px;
}

.column-setting :deep(.ant-checkbox-wrapper) {
  display: flex;
  margin-bottom: 4px;
}
</style>
