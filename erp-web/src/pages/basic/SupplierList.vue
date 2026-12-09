<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="名称 / 编号 / 联系人 / 手机号" allow-clear
                   style="width: 260px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="supplierType" placeholder="全部类型" allow-clear style="width: 130px"
                    :options="SUPPLIER_TYPE.map(item => ({ value: item.value, label: item.label }))" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="supplierCategory" placeholder="全部分类" allow-clear style="width: 130px"
                    :options="SUPPLIER_CATEGORY.map(item => ({ value: item.value, label: item.label }))" />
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
          <a-button type="primary" @click="onCreate">新增供应商</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <SupplierModal v-model:visible="modalVisible" :supplier-id="editingId" @saved="onSaved" />

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'name'">
          <div class="supplier-name">{{ record.name }}</div>
          <div v-if="record.supplierNo" class="supplier-sub">{{ record.supplierNo }}</div>
        </template>
        <template v-if="column.key === 'supplierType'">
          <a-tag :color="colorOf(SUPPLIER_TYPE, record.supplierType)">
            {{ labelOf(SUPPLIER_TYPE, record.supplierType) }}
          </a-tag>
        </template>
        <template v-if="column.key === 'supplierCategory'">
          {{ labelOf(SUPPLIER_CATEGORY, record.supplierCategory) }}
        </template>
        <template v-if="column.key === 'taxRate'">
          {{ formatTaxRate(record.taxRate) }}
        </template>
        <template v-if="column.key === 'beginNeedPay'">
          {{ formatAmount(record.beginNeedPay) }}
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
import { message, Modal } from 'ant-design-vue'
import dayjs from 'dayjs'
import { deleteSupplier, pageSupplier, updateSupplierStatus } from '@/api/basic/supplier.js'
import { SUPPLIER_CATEGORY, SUPPLIER_TYPE, colorOf, labelOf } from '@/utils/dict.js'
import { formatAmount, formatTaxRate } from '@/utils/number.js'
import { createPagination } from '@/utils/pagination.js'
import SupplierModal from './modules/SupplierModal.vue'

const data = ref([])
const loading = ref(false)
const keyword = ref('')
const supplierType = ref(undefined)
const supplierCategory = ref(undefined)
const enabled = ref(undefined)
const pagination = createPagination()

const columns = [
  { title: '序号', key: 'index' },
  { title: '供应商', dataIndex: 'name', key: 'name' },
  { title: '类型', dataIndex: 'supplierType', key: 'supplierType' },
  { title: '分类', dataIndex: 'supplierCategory', key: 'supplierCategory' },
  { title: '联系人', dataIndex: 'contacts', key: 'contacts' },
  { title: '手机号码', dataIndex: 'mobile', key: 'mobile' },
  { title: '联系电话', dataIndex: 'phone', key: 'phone' },
  { title: '税率', dataIndex: 'taxRate', key: 'taxRate' },
  { title: '期初应付', dataIndex: 'beginNeedPay', key: 'beginNeedPay' },
  { title: '状态', dataIndex: 'enabled', key: 'enabled' },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime' },
  { title: '操作', key: 'action' },
]

const formatDateTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'

const buildQuery = () => ({
  keyword: keyword.value,
  supplierType: supplierType.value,
  supplierCategory: supplierCategory.value,
  enabled: enabled.value,
  pageNum: pagination.value.current,
  pageSize: pagination.value.pageSize,
})

const loadData = () => {
  loading.value = true
  pageSupplier(buildQuery()).then(res => {
    data.value = res.data.data.records || []
    pagination.value.total = res.data.data.total
  }).catch(err => {
    message.error('网络连接超时，请检查网络后再试')
    console.log('供应商列表加载失败', err)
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
  supplierType.value = undefined
  supplierCategory.value = undefined
  enabled.value = undefined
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
  const target = !record.enabled
  updateSupplierStatus(record.id, target).then(() => {
    message.success(target ? '已启用' : '已停用')
    loadData()
  }).catch(err => {
    console.log('供应商状态更新失败', err)
  })
}

const onDelete = record => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除供应商「${record.name}」吗？已被采购单据引用时不能删除。`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      return deleteSupplier(record.id).then(() => {
        message.success('删除成功')
        loadData()
      }).catch(err => {
        console.log('供应商删除失败', err)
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

.supplier-name {
  font-weight: 500;
}

.supplier-sub {
  color: #999;
  font-size: 12px;
}
</style>
