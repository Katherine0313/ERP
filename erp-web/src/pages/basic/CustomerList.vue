<script setup>
import { computed, onMounted, ref } from 'vue'
import { message, Modal } from 'ant-design-vue'
import {
    batchCustomerStatus,
    deleteCustomer,
    exportCustomer,
    pageCustomer,
    updateCustomerStatus,
} from '@/api/basic/customer.js'
import { useListPage } from '@/composables/useListPage.js'
import { CUSTOMER_LEVEL, CUSTOMER_TYPE, colorOf, labelOf } from '@/utils/dict.js'
import { formatAmount, formatTaxRate } from '@/utils/number.js'
import CustomerModal from './modules/CustomerModal.vue'
import CustomerImportModal from './modules/CustomerImportModal.vue'

// ---------------- 列表 ----------------
const queryWithDefaults = {
    keyword: '',
    customerType: undefined,
    customerLevel: undefined,
    enabled: undefined,
}
const { records, total, loading, pageNum, pageSize, query, load, handleSearch, handleReset, handlePageChange } =
    useListPage(pageCustomer, queryWithDefaults)

// 可勾选的全部数据列（序号列固定在最前，操作列固定在最后）
const allColumns = [
    { title: '客户名称', key: 'name', width: 200 },
    { title: '客户编号', dataIndex: 'customerNo', key: 'customerNo', width: 130 },
    { title: '客户类型', dataIndex: 'customerType', key: 'customerType', width: 100, align: 'center' },
    { title: '客户等级', dataIndex: 'customerLevel', key: 'customerLevel', width: 90, align: 'center' },
    { title: '联系人', dataIndex: 'contacts', key: 'contacts', width: 100 },
    { title: '手机号码', dataIndex: 'mobile', key: 'mobile', width: 130 },
    { title: '联系电话', dataIndex: 'phone', key: 'phone', width: 130 },
    { title: '电子邮箱', dataIndex: 'email', key: 'email', width: 180 },
    { title: '期初应收', dataIndex: 'beginNeedGet', key: 'beginNeedGet', width: 120, align: 'right' },
    { title: '税率', dataIndex: 'taxRate', key: 'taxRate', width: 90, align: 'right' },
    { title: '排序', dataIndex: 'sort', key: 'sort', width: 80, align: 'center' },
    { title: '状态', dataIndex: 'enabled', key: 'enabled', width: 90, align: 'center' },
]
const allColumnKeys = allColumns.map(item => item.key)

// 列设置：勾选要显示的列，选择结果持久化到 localStorage
const COLUMN_STORAGE_KEY = 'basic_customer_columns'
const visibleColumnKeys = ref([...allColumnKeys])

function loadColumnSetting() {
    const saved = localStorage.getItem(COLUMN_STORAGE_KEY)
    if (!saved) {
        return
    }
    try {
        const keys = JSON.parse(saved)
        if (Array.isArray(keys) && keys.length > 0) {
            visibleColumnKeys.value = keys.filter(key => allColumnKeys.includes(key))
        }
    } catch (error) {
        // 配置损坏时忽略，用默认列
    }
}

function onColumnChange(checkedKeys) {
    visibleColumnKeys.value = checkedKeys
    localStorage.setItem(COLUMN_STORAGE_KEY, JSON.stringify(checkedKeys))
}

const columns = computed(() => {
    const chosen = allColumns.filter(item => visibleColumnKeys.value.includes(item.key))
    return [
        { title: '序号', key: 'index', width: 60, align: 'center' },
        ...chosen,
        { title: '操作', key: 'action', width: 190, align: 'center' },
    ]
})

// ---------------- 勾选 ----------------
const selectedRowKeys = ref([])
const rowSelection = {
    selectedRowKeys,
    onChange(keys) {
        selectedRowKeys.value = keys
    },
}

// ---------------- 新增 / 修改弹窗 ----------------
const modalVisible = ref(false)
const editingId = ref(null)

function onCreate() {
    editingId.value = null
    modalVisible.value = true
}

function onEdit(record) {
    editingId.value = record.id
    modalVisible.value = true
}

function onSaved() {
    modalVisible.value = false
    selectedRowKeys.value = []
    load()
}

// ---------------- 导入 ----------------
const importVisible = ref(false)

function onImported() {
    selectedRowKeys.value = []
    load()
}

// ---------------- 批量操作 ----------------
function requireSelection() {
    if (selectedRowKeys.value.length === 0) {
        message.warning('请先选择客户')
        return false
    }
    return true
}

async function onBatchStatus(enabled) {
    if (!requireSelection()) return
    const count = selectedRowKeys.value.length
    await batchCustomerStatus([...selectedRowKeys.value], enabled)
    message.success(enabled ? `已启用 ${count} 个客户` : `已停用 ${count} 个客户`)
    selectedRowKeys.value = []
    await load()
}

function onBatchDelete() {
    if (!requireSelection()) return
    const count = selectedRowKeys.value.length
    Modal.confirm({
        title: '批量删除确认',
        content: `确定要删除选中的 ${count} 个客户吗？`,
        okText: '确定',
        cancelText: '取消',
        okType: 'danger',
        async onOk() {
            for (const id of selectedRowKeys.value) {
                await deleteCustomer(id)
            }
            selectedRowKeys.value = []
            message.success(`已删除 ${count} 个客户`)
            await load()
        },
    })
}

// ---------------- 单条操作 ----------------
async function onToggleStatus(record) {
    const target = !record.enabled
    await updateCustomerStatus(record.id, target)
    message.success(target ? '已启用' : '已停用')
    await load()
}

function onDelete(record) {
    Modal.confirm({
        title: '删除确认',
        content: `确定要删除客户「${record.name}」吗？`,
        okText: '确定',
        cancelText: '取消',
        okType: 'danger',
        async onOk() {
            await deleteCustomer(record.id)
            message.success('删除成功')
            await load()
        },
    })
}

async function onExport() {
    const res = await exportCustomer(query)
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
}

onMounted(() => {
    loadColumnSetting()
    load()
})
</script>

<template>
  <a-card :bordered="false">
    <!-- 查询区 -->
    <a-form :model="query" layout="inline" @finish="handleSearch">
      <a-form-item label="客户名称/编号">
        <a-input
            v-model:value="query.keyword"
            placeholder="名称 / 编号 / 公司全称 / 联系人 / 手机号"
            allow-clear
            style="width: 260px"
        />
      </a-form-item>
      <a-form-item label="客户类型">
        <a-select
            v-model:value="query.customerType"
            placeholder="全部类型"
            allow-clear
            style="width: 130px"
            :options="CUSTOMER_TYPE.map(item => ({ value: item.value, label: item.label }))"
        />
      </a-form-item>
      <a-form-item label="客户等级">
        <a-select
            v-model:value="query.customerLevel"
            placeholder="全部等级"
            allow-clear
            style="width: 120px"
            :options="CUSTOMER_LEVEL.map(item => ({ value: item.value, label: item.label }))"
        />
      </a-form-item>
      <a-form-item label="状态">
        <a-select
            v-model:value="query.enabled"
            placeholder="全部状态"
            allow-clear
            style="width: 120px"
            :options="[{ value: true, label: '启用' }, { value: false, label: '停用' }]"
        />
      </a-form-item>
      <a-form-item>
        <a-space>
          <a-button type="primary" html-type="submit">查询</a-button>
          <a-button @click="handleReset">重置</a-button>
        </a-space>
      </a-form-item>
    </a-form>

    <!-- 工具栏 -->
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
              <a-checkbox-group
                  v-model:value="visibleColumnKeys"
                  :options="allColumns.map(item => ({ label: item.title, value: item.key }))"
                  @change="onColumnChange"
              />
            </div>
          </template>
          <a-button>列设置 ▾</a-button>
        </a-popover>
        <a-button @click="load">刷新</a-button>
      </a-space>
    </div>

    <!-- 表格 -->
    <a-table
        :columns="columns"
        :data-source="records"
        :loading="loading"
        :pagination="false"
        :row-selection="rowSelection"
        row-key="id"
        size="middle"
        bordered
    >
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pageNum - 1) * pageSize + index + 1 }}
        </template>

        <template v-else-if="column.key === 'name'">
          <div class="customer-name">{{ record.name }}</div>
          <div v-if="record.customerType === '1' && record.companyName" class="customer-sub">
            {{ record.companyName }}
          </div>
        </template>

        <template v-else-if="column.key === 'customerType'">
          <a-tag :color="colorOf(CUSTOMER_TYPE, record.customerType)">
            {{ labelOf(CUSTOMER_TYPE, record.customerType) }}
          </a-tag>
        </template>

        <template v-else-if="column.key === 'beginNeedGet'">
          {{ formatAmount(record.beginNeedGet) }}
        </template>

        <template v-else-if="column.key === 'taxRate'">
          {{ formatTaxRate(record.taxRate) }}
        </template>

        <template v-else-if="column.key === 'enabled'">
          <a-tag :color="record.enabled ? 'success' : 'default'">
            {{ record.enabled ? '启用' : '停用' }}
          </a-tag>
        </template>

        <template v-else-if="column.key === 'action'">
          <a-space>
            <a-button type="link" size="small" @click="onEdit(record)">修改</a-button>
            <a-button type="link" size="small" @click="onToggleStatus(record)">
              {{ record.enabled ? '停用' : '启用' }}
            </a-button>
            <a-button type="link" size="small" danger @click="onDelete(record)">删除</a-button>
          </a-space>
        </template>
      </template>
    </a-table>

    <!-- 分页 -->
    <div class="pager">
      <a-pagination
          :current="pageNum"
          :page-size="pageSize"
          :total="total"
          :page-size-options="['10', '20', '50', '100']"
          show-size-changer
          show-quick-jumper
          :show-total="(t) => `共 ${t} 条`"
          @change="handlePageChange"
      />
    </div>

    <CustomerModal
        v-model:visible="modalVisible"
        :customer-id="editingId"
        @saved="onSaved"
    />
    <CustomerImportModal
        v-model:visible="importVisible"
        @imported="onImported"
    />
  </a-card>
</template>

<style scoped>
.toolbar {
  margin-bottom: 12px;
}

.pager {
  margin-top: 16px;
  text-align: right;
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
