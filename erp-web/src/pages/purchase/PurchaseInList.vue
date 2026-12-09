<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="入库单号 / 供应商 / 订单号" allow-clear style="width: 250px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="supplierId" show-search option-filter-prop="label" allow-clear
                    placeholder="全部供应商" style="width: 220px" :options="supplierOptions" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="depotId" allow-clear placeholder="全部仓库" style="width: 150px"
                    :options="depotOptions" />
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
          <a-button type="primary" @click="onCreate">新增采购入库</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <PurchaseInModal v-model:visible="modalVisible" :in-id="editingId" @saved="onSaved" />
    <PurchaseBillDetailModal v-model:visible="detailVisible" bill-type="IN" :bill-id="detailId" />
    <PurchaseReturnModal v-model:visible="returnModalVisible" :initial-in-id="sourceInId" @saved="onReturnSaved" />

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'bizDate'">{{ formatDate(record.bizDate) }}</template>
        <template v-if="column.key === 'totalQty'">{{ formatQuantity(record.totalQty) }}</template>
        <template v-if="column.key === 'totalAmount'">{{ formatAmount(record.totalAmount) }}</template>
        <template v-if="column.key === 'totalTaxAmount'">{{ formatAmount(record.totalTaxAmount) }}</template>
        <template v-if="column.key === 'finalAmount'">{{ formatAmount(record.finalAmount) }}</template>
        <template v-if="column.key === 'status'">
          <a-tag :color="(PURCHASE_BILL_STATUS[record.status] || {}).color || 'default'">
            {{ (PURCHASE_BILL_STATUS[record.status] || {}).text || '-' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onView(record)">详情</a-button>
          <a-button v-if="record.status === '0'" type="link" size="small" @click="onEdit(record)">编辑</a-button>
          <a-button v-if="record.status === '0'" type="link" size="small" @click="onAudit(record)">审核</a-button>
          <a-button v-if="record.status === '1'" type="link" size="small" @click="onUnaudit(record)">反审核</a-button>
          <a-button v-if="record.status === '1'" type="link" size="small" @click="onCreateReturn(record)">生成退货单</a-button>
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
  auditPurchaseIn,
  deletePurchaseIn,
  pagePurchaseIn,
  unauditPurchaseIn,
  voidPurchaseIn,
} from '@/api/purchase/purchaseIn.js'
import { listSupplier } from '@/api/basic/supplier.js'
import { listDepotOptions } from '@/api/warehouse/bill.js'
import { PURCHASE_BILL_STATUS } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import { createPagination } from '@/utils/pagination.js'
import PurchaseInModal from './modules/PurchaseInModal.vue'
import PurchaseBillDetailModal from './modules/PurchaseBillDetailModal.vue'
import PurchaseReturnModal from './modules/PurchaseReturnModal.vue'

const data = ref([])
const loading = ref(false)
const keyword = ref('')
const supplierId = ref(undefined)
const depotId = ref(undefined)
const status = ref(undefined)
const bizDateRange = ref(undefined)
const pagination = createPagination()
const supplierOptions = ref([])
const depotOptions = ref([])

const statusOptions = Object.keys(PURCHASE_BILL_STATUS).map(value => ({
  value,
  label: PURCHASE_BILL_STATUS[value].text,
}))

const columns = [
  { title: '序号', key: 'index' },
  { title: '入库单号', dataIndex: 'inNo', key: 'inNo' },
  { title: '供应商', dataIndex: 'supplierName', key: 'supplierName' },
  { title: '来源订单', dataIndex: 'orderNo', key: 'orderNo' },
  { title: '入库仓', dataIndex: 'depotName', key: 'depotName' },
  { title: '业务日期', dataIndex: 'bizDate', key: 'bizDate' },
  { title: '数量', dataIndex: 'totalQty', key: 'totalQty' },
  { title: '不含税金额', dataIndex: 'totalAmount', key: 'totalAmount' },
  { title: '价税合计', dataIndex: 'totalTaxAmount', key: 'totalTaxAmount' },
  { title: '应付总额', dataIndex: 'finalAmount', key: 'finalAmount' },
  { title: '状态', dataIndex: 'status', key: 'status' },
  { title: '操作', key: 'action' },
]

const formatDate = value => value ? dayjs(value).format('YYYY-MM-DD') : '-'

const buildQuery = () => {
  const params = {
    keyword: keyword.value,
    supplierId: supplierId.value,
    depotId: depotId.value,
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
  pagePurchaseIn(buildQuery()).then(res => {
    data.value = res.data.data.records || []
    pagination.value.total = res.data.data.total
  }).catch(err => {
    message.error('网络连接超时，请检查网络后再试')
    console.log('采购入库列表加载失败', err)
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
  supplierId.value = undefined
  depotId.value = undefined
  status.value = undefined
  bizDateRange.value = undefined
  handleSearch()
}

const loadOptions = () => {
  listSupplier().then(res => {
    supplierOptions.value = (res.data.data || []).map(item => ({ value: item.id, label: item.name }))
  }).catch(err => console.log('供应商下拉加载失败', err))
  listDepotOptions({ enabled: true }).then(res => {
    depotOptions.value = (res.data.data || []).map(item => ({ value: item.id, label: item.depotName }))
  }).catch(err => console.log('仓库下拉加载失败', err))
}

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

const returnModalVisible = ref(false)
const sourceInId = ref(null)
const onCreateReturn = record => {
  sourceInId.value = record.id
  returnModalVisible.value = true
}
const onReturnSaved = () => {
  returnModalVisible.value = false
  loadData()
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
        console.log('采购入库操作失败', err)
      })
    },
  })
}

const onAudit = record => confirmAction('审核确认', `确定审核采购入库单「${record.inNo}」吗？审核后将增加库存。`,
    () => auditPurchaseIn(record.id))
const onUnaudit = record => confirmAction('反审核确认', `确定反审核采购入库单「${record.inNo}」吗？库存将被冲回。`,
    () => unauditPurchaseIn(record.id))
const onVoid = record => confirmAction('作废确认', `确定作废采购入库单「${record.inNo}」吗？`,
    () => voidPurchaseIn(record.id), 'danger')
const onDelete = record => confirmAction('删除确认', `确定删除采购入库单「${record.inNo}」吗？`,
    () => deletePurchaseIn(record.id), 'danger')

onMounted(() => {
  loadOptions()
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
