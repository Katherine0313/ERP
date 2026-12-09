<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="采购单号 / 供应商 / 来源单号" allow-clear style="width: 250px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="supplierId" show-search option-filter-prop="label" allow-clear
                    placeholder="全部供应商" style="width: 220px" :options="supplierOptions" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="status" placeholder="全部状态" allow-clear style="width: 120px"
                    :options="statusOptions" />
        </a-form-item>
        <a-form-item>
          <a-range-picker v-model:value="bizDateRange" style="width: 240px" />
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
          <a-button type="primary" @click="onCreate">新增采购订单</a-button>
          <a-button :disabled="selectedRowKeys.length === 0" @click="onBatchAudit">审核</a-button>
          <a-button :disabled="selectedRowKeys.length === 0" @click="onBatchUnaudit">反审核</a-button>
          <a-button :disabled="selectedRowKeys.length === 0" @click="onBatchCreateIn">生成入库单</a-button>
          <a-button danger :disabled="selectedRowKeys.length === 0" @click="onBatchVoid">作废</a-button>
          <a-button danger :disabled="selectedRowKeys.length === 0" @click="onBatchDelete">删除</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <PurchaseOrderModal v-model:visible="modalVisible" :order-id="editingId" @saved="onSaved" />
    <PurchaseBillDetailModal v-model:visible="detailVisible" bill-type="ORDER" :bill-id="detailId" />
    <PurchaseInModal v-model:visible="inModalVisible" :initial-order-id="sourceOrderId" @saved="onInSaved" />

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             :row-selection="rowSelection" row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'bizDate'">{{ formatDate(record.bizDate) }}</template>
        <template v-if="column.key === 'totalQty'">{{ formatQuantity(record.totalQty) }}</template>
        <template v-if="column.key === 'totalAmount'">{{ formatAmount(record.totalAmount) }}</template>
        <template v-if="column.key === 'taxAmount'">{{ formatAmount(record.taxAmount) }}</template>
        <template v-if="column.key === 'totalTaxAmount'">{{ formatAmount(record.totalTaxAmount) }}</template>
        <template v-if="column.key === 'finalAmount'">{{ formatAmount(record.finalAmount) }}</template>
        <template v-if="column.key === 'executeStatus'">
          <a-tag :color="(PURCHASE_EXECUTE_STATUS[record.executeStatus] || {}).color || 'default'">
            {{ (PURCHASE_EXECUTE_STATUS[record.executeStatus] || {}).text || '-' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="(PURCHASE_BILL_STATUS[record.status] || {}).color || 'default'">
            {{ (PURCHASE_BILL_STATUS[record.status] || {}).text || '-' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'action'">
          <a-space size="small">
            <a-button type="link" size="small" @click="onView(record)">详情</a-button>
            <a-button v-if="record.status === '0'" type="link" size="small" @click="onEdit(record)">编辑</a-button>
          </a-space>
        </template>
      </template>
    </a-table>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import { message, Modal } from 'ant-design-vue'
import dayjs from 'dayjs'
import {
  auditPurchaseOrder,
  deletePurchaseOrder,
  pagePurchaseOrder,
  unauditPurchaseOrder,
  voidPurchaseOrder,
} from '@/api/purchase/order.js'
import { listSupplier } from '@/api/basic/supplier.js'
import { PURCHASE_BILL_STATUS, PURCHASE_EXECUTE_STATUS } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import { createPagination } from '@/utils/pagination.js'
import PurchaseOrderModal from './modules/PurchaseOrderModal.vue'
import PurchaseBillDetailModal from './modules/PurchaseBillDetailModal.vue'
import PurchaseInModal from './modules/PurchaseInModal.vue'

const data = ref([])
const loading = ref(false)
const keyword = ref('')
const supplierId = ref(undefined)
const status = ref(undefined)
const bizDateRange = ref(undefined)
const pagination = createPagination()
const supplierOptions = ref([])

// ====================== 勾选 =====================
const selectedRowKeys = ref([])
const rowSelection = computed(() => ({
  selectedRowKeys: selectedRowKeys.value,
  onChange(keys) {
    selectedRowKeys.value = keys
  },
}))
// 当前页中已勾选的单据
const selectedRecords = computed(() => data.value.filter(item => selectedRowKeys.value.includes(item.id)))

const statusOptions = Object.keys(PURCHASE_BILL_STATUS).map(value => ({
  value,
  label: PURCHASE_BILL_STATUS[value].text,
}))

const columns = [
  { title: '序号', key: 'index' },
  { title: '采购单号', dataIndex: 'orderNo', key: 'orderNo' },
  { title: '供应商', dataIndex: 'supplierName', key: 'supplierName' },
  { title: '业务日期', dataIndex: 'bizDate', key: 'bizDate' },
  { title: '数量', dataIndex: 'totalQty', key: 'totalQty' },
  { title: '不含税金额', dataIndex: 'totalAmount', key: 'totalAmount' },
  { title: '税额', dataIndex: 'taxAmount', key: 'taxAmount' },
  { title: '价税合计', dataIndex: 'totalTaxAmount', key: 'totalTaxAmount' },
  { title: '应付总额', dataIndex: 'finalAmount', key: 'finalAmount' },
  { title: '入库进度', dataIndex: 'executeStatus', key: 'executeStatus' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '操作', key: 'action' },
]

const formatDate = value => value ? dayjs(value).format('YYYY-MM-DD') : '-'

const buildQuery = () => {
  const params = {
    keyword: keyword.value,
    supplierId: supplierId.value,
    status: status.value,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }
  if (bizDateRange.value && bizDateRange.value.length === 2) {
    params.bizDateStart = bizDateRange.value[0].format('YYYY-MM-DD')
    params.bizDateEnd = bizDateRange.value[1].format('YYYY-MM-DD')
  }
  return params
}

const loadData = () => {
  loading.value = true
  pagePurchaseOrder(buildQuery()).then(res => {
    data.value = res.data.data.records || []
    pagination.value.total = res.data.data.total
  }).catch(err => {
    message.error('网络连接超时，请检查网络后再试')
    console.log('采购订单列表加载失败', err)
  }).finally(() => {
    loading.value = false
  })
}

const handleTableChange = pag => {
  pagination.value.current = pag.current
  pagination.value.pageSize = pag.pageSize
  selectedRowKeys.value = []
  loadData()
}

const handleSearch = () => {
  pagination.value.current = 1
  selectedRowKeys.value = []
  loadData()
}

const handleReset = () => {
  keyword.value = ''
  supplierId.value = undefined
  status.value = undefined
  bizDateRange.value = undefined
  handleSearch()
}

const loadSupplierOptions = () => {
  listSupplier().then(res => {
    supplierOptions.value = (res.data.data || []).map(item => ({ value: item.id, label: item.name }))
  }).catch(err => console.log('供应商下拉加载失败', err))
}

const canUnaudit = record => record.status === '1' && record.executeStatus === '0'
const canCreateIn = record => record.status === '1' && record.executeStatus !== '2'
const canVoid = record => record.status !== '2' && (record.status !== '1' || record.executeStatus === '0')
const canDelete = record => record.status === '0' || record.status === '2'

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

const detailVisible = ref(false)
const detailId = ref(null)
const onView = record => {
  detailId.value = record.id
  detailVisible.value = true
}

const inModalVisible = ref(false)
const sourceOrderId = ref(null)
const onInSaved = () => {
  inModalVisible.value = false
  selectedRowKeys.value = []
  loadData()
}

// ====================== 批量操作 =====================
// 取出勾选的单据并校验是否都满足操作条件；不满足时提示并终止
const pickSelected = (label, check, reason) => {
  const records = selectedRecords.value
  if (records.length === 0) {
    message.warning(`请先勾选要${label}的采购订单`)
    return null
  }
  if (records.some(item => !check(item))) {
    message.warning(`所选订单中有不满足${label}条件的单据（${reason}），请重新勾选`)
    return null
  }
  return records
}

const confirmBatch = (title, content, actions, okType = 'primary') => {
  Modal.confirm({
    title,
    content,
    okText: '确定',
    cancelText: '取消',
    okType,
    onOk() {
      return Promise.all(actions.map(action => action())).then(() => {
        message.success('操作成功')
        selectedRowKeys.value = []
        loadData()
      }).catch(err => {
        console.log('采购订单批量操作失败', err)
      })
    },
  })
}

const onBatchAudit = () => {
  const records = pickSelected('审核', item => item.status === '0', '只有待审核的单据可审核')
  if (!records) return
  confirmBatch('批量审核确认', `确定审核选中的 ${records.length} 个采购订单吗？`,
      records.map(item => () => auditPurchaseOrder(item.id)))
}

const onBatchUnaudit = () => {
  const records = pickSelected('反审核', canUnaudit, '只有已审核且未入库的单据可反审核')
  if (!records) return
  confirmBatch('批量反审核确认', `确定反审核选中的 ${records.length} 个采购订单吗？`,
      records.map(item => () => unauditPurchaseOrder(item.id)))
}

const onBatchVoid = () => {
  const records = pickSelected('作废', canVoid, '已全部入库的单据不能作废')
  if (!records) return
  confirmBatch('批量作废确认', `确定作废选中的 ${records.length} 个采购订单吗？`,
      records.map(item => () => voidPurchaseOrder(item.id)), 'danger')
}

const onBatchDelete = () => {
  const records = pickSelected('删除', canDelete, '只有待审核或已作废的单据可删除')
  if (!records) return
  confirmBatch('批量删除确认', `确定删除选中的 ${records.length} 个采购订单吗？`,
      records.map(item => () => deletePurchaseOrder(item.id)), 'danger')
}

// 一张订单只能生成一张入库单，因此限定只勾选一条
const onBatchCreateIn = () => {
  const records = pickSelected('生成入库单', canCreateIn, '只有已审核且未全部入库的单据可生成入库单')
  if (!records) return
  if (records.length !== 1) {
    message.warning('生成入库单请只勾选一个采购订单')
    return
  }
  sourceOrderId.value = records[0].id
  inModalVisible.value = true
}

onMounted(() => {
  loadSupplierOptions()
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

</style>
