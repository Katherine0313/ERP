<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="单号 / 需求部门 / 申请人" allow-clear style="width: 240px" />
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
          <a-button type="primary" @click="onCreate">新增请购单</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <PurchaseRequisitionModal v-model:visible="modalVisible" :requisition-id="editingId" @saved="onSaved" />
    <PurchaseBillDetailModal v-model:visible="detailVisible" bill-type="REQUISITION" :bill-id="detailId" />

    <a-modal :visible="toOrderVisible" title="请购单转采购订单" width="520px"
             :confirm-loading="toOrderSubmitting" ok-text="生成订单" cancel-text="取消"
             @ok="onConfirmToOrder" @cancel="toOrderVisible = false">
      <a-form layout="vertical">
        <a-form-item label="供应商" required>
          <a-select v-model:value="toOrderForm.supplierId" show-search option-filter-prop="label"
                    :options="supplierOptions" placeholder="请选择供应商" />
        </a-form-item>
        <a-form-item label="业务日期" required>
          <a-date-picker v-model:value="toOrderForm.bizDate" style="width: 100%" />
        </a-form-item>
        <a-form-item label="期望到货日期">
          <a-date-picker v-model:value="toOrderForm.expectDate" style="width: 100%" />
        </a-form-item>
        <a-form-item label="备注">
          <a-input v-model:value="toOrderForm.remark" :maxlength="500" placeholder="转单备注" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'bizDate'">{{ formatDate(record.bizDate) }}</template>
        <template v-if="column.key === 'expectDate'">{{ formatDate(record.expectDate) }}</template>
        <template v-if="column.key === 'totalQty'">{{ formatQuantity(record.totalQty) }}</template>
        <template v-if="column.key === 'totalAmount'">{{ formatAmount(record.totalAmount) }}</template>
        <template v-if="column.key === 'transferStatus'">
          <a-tag :color="(PURCHASE_TRANSFER_STATUS[record.transferStatus] || {}).color || 'default'">
            {{ (PURCHASE_TRANSFER_STATUS[record.transferStatus] || {}).text || '-' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="(PURCHASE_BILL_STATUS[record.status] || {}).color || 'default'">
            {{ (PURCHASE_BILL_STATUS[record.status] || {}).text || '-' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onView(record)">详情</a-button>
          <a-button v-if="record.status === '0'" type="link" size="small" @click="onEdit(record)">编辑</a-button>
          <a-button v-if="record.status === '0'" type="link" size="small" @click="onAudit(record)">审核</a-button>
          <a-button v-if="canUnaudit(record)" type="link" size="small" @click="onUnaudit(record)">反审核</a-button>
          <a-button v-if="canToOrder(record)" type="link" size="small" @click="onToOrder(record)">转采购订单</a-button>
          <a-button v-if="record.status === '0'" type="link" size="small" danger @click="onVoid(record)">作废</a-button>
          <a-button v-if="canDelete(record)" type="link" size="small" danger @click="onDelete(record)">删除</a-button>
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
import {
  auditRequisition,
  deleteRequisition,
  pageRequisition,
  toPurchaseOrder,
  unauditRequisition,
  voidRequisition,
} from '@/api/purchase/requisition.js'
import { listSupplier } from '@/api/basic/supplier.js'
import { PURCHASE_BILL_STATUS, PURCHASE_TRANSFER_STATUS } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import { createPagination } from '@/utils/pagination.js'
import PurchaseRequisitionModal from './modules/PurchaseRequisitionModal.vue'
import PurchaseBillDetailModal from './modules/PurchaseBillDetailModal.vue'

const data = ref([])
const loading = ref(false)
const keyword = ref('')
const status = ref(undefined)
const bizDateRange = ref(undefined)
const pagination = createPagination()

const statusOptions = Object.keys(PURCHASE_BILL_STATUS).map(value => ({
  value,
  label: PURCHASE_BILL_STATUS[value].text,
}))

const columns = [
  { title: '序号', key: 'index' },
  { title: '请购单号', dataIndex: 'requisitionNo', key: 'requisitionNo' },
  { title: '需求部门', dataIndex: 'deptName', key: 'deptName' },
  { title: '申请人', dataIndex: 'applyName', key: 'applyName' },
  { title: '业务日期', dataIndex: 'bizDate', key: 'bizDate' },
  { title: '期望到货', dataIndex: 'expectDate', key: 'expectDate' },
  { title: '数量', dataIndex: 'totalQty', key: 'totalQty' },
  { title: '预估金额', dataIndex: 'totalAmount', key: 'totalAmount' },
  { title: '转单进度', dataIndex: 'transferStatus', key: 'transferStatus' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '操作', key: 'action' },
]

const formatDate = value => value ? dayjs(value).format('YYYY-MM-DD') : '-'

const buildQuery = () => {
  const params = {
    keyword: keyword.value,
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
  pageRequisition(buildQuery()).then(res => {
    data.value = res.data.data.records || []
    pagination.value.total = res.data.data.total
  }).catch(err => {
    message.error('网络连接超时，请检查网络后再试')
    console.log('请购单列表加载失败', err)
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
  bizDateRange.value = undefined
  handleSearch()
}

const canUnaudit = record => record.status === '1' && record.transferStatus === '0'
const canToOrder = record => record.status === '1' && record.transferStatus !== '2'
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

const confirmAction = (title, content, action, okType = 'primary') => {
  Modal.confirm({
    title,
    content,
    okText: '确定',
    cancelText: '取消',
    okType,
    onOk() {
      return action().then(() => {
        message.success('操作成功')
        loadData()
      }).catch(err => {
        console.log('请购单操作失败', err)
      })
    },
  })
}

const onAudit = record => confirmAction('审核确认', `确定审核请购单「${record.requisitionNo}」吗？`,
    () => auditRequisition(record.id))
const onUnaudit = record => confirmAction('反审核确认', `确定反审核请购单「${record.requisitionNo}」吗？`,
    () => unauditRequisition(record.id))
const onVoid = record => confirmAction('作废确认', `确定作废请购单「${record.requisitionNo}」吗？`,
    () => voidRequisition(record.id), 'danger')
const onDelete = record => confirmAction('删除确认', `确定删除请购单「${record.requisitionNo}」吗？`,
    () => deleteRequisition(record.id), 'danger')

// ---------------- 转采购订单 ----------------
const supplierOptions = ref([])
const toOrderVisible = ref(false)
const toOrderSubmitting = ref(false)
const toOrderTarget = ref(null)
const toOrderForm = ref({ supplierId: undefined, bizDate: dayjs(), expectDate: null, remark: '' })

const loadSupplierOptions = () => {
  listSupplier().then(res => {
    supplierOptions.value = (res.data.data || []).map(item => ({
      value: item.id,
      label: `${item.name}${item.supplierNo ? '（' + item.supplierNo + '）' : ''}`,
    }))
  }).catch(err => console.log('供应商下拉加载失败', err))
}

const onToOrder = record => {
  toOrderTarget.value = record
  toOrderForm.value = { supplierId: undefined, bizDate: dayjs(), expectDate: null, remark: '' }
  toOrderVisible.value = true
}

const onConfirmToOrder = () => {
  const form = toOrderForm.value
  if (!form.supplierId) {
    message.warning('请选择供应商')
    return
  }
  toOrderSubmitting.value = true
  toPurchaseOrder(toOrderTarget.value.id, {
    supplierId: form.supplierId,
    bizDate: form.bizDate.format('YYYY-MM-DDTHH:mm:ss'),
    expectDate: form.expectDate ? form.expectDate.format('YYYY-MM-DDTHH:mm:ss') : null,
    remark: form.remark || null,
  }).then(() => {
    message.success('已生成采购订单草稿，请到采购订单审核')
    toOrderVisible.value = false
    loadData()
  }).catch(err => {
    console.log('请购单转单失败', err)
  }).finally(() => {
    toOrderSubmitting.value = false
  })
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
