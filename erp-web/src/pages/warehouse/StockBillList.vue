<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="单号/对方单位" allow-clear style="width: 180px" />
        </a-form-item>
        <a-form-item v-if="typeOptions.length > 1">
          <a-select v-model:value="queryType" :options="typeOptions" style="width: 130px"
                    @change="handleSearch" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="status" allow-clear placeholder="全部状态" style="width: 120px"
                    :options="statusOptions" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="depotId" allow-clear placeholder="全部仓库" style="width: 150px"
                    :options="depotOptions" />
        </a-form-item>
        <a-form-item>
          <a-range-picker v-model:value="bizDateRange" value-format="YYYY-MM-DD" style="width: 240px" />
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
          <a-button type="primary" @click="onCreate">新增{{ billLabel }}</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <StockBillModal v-model:visible="modalVisible" :bill-id="editingId" :bill-type="queryType"
                    :type-options="typeOptions" :bill-label="billLabel"
                    :initial-source-id="initialSourceId" @saved="onSaved" />
    <StockBillDetailModal v-model:visible="detailVisible" :bill-id="detailId" :bill-label="billLabel"
                          @changed="loadData" @edit="onDetailEdit" />

    <a-table class="title" :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             :scroll="{ x: 1900 }" row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{column, record, index}">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'bizDate'">
          {{ formatDateTime(record.bizDate) }}
        </template>
        <template v-if="column.key === 'totalQty'">
          {{ formatQuantity(record.totalQty) }}
        </template>
        <template v-if="column.key === 'totalAmount'">
          {{ formatAmount(record.totalAmount) }}
        </template>
        <template v-if="column.key === 'totalCostAmount'">
          {{ formatAmount(record.totalCostAmount) }}
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="(STOCK_BILL_STATUS[record.status] || {}).color || 'default'">
            {{ (STOCK_BILL_STATUS[record.status] || {}).text || '-' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'auditTime'">
          {{ formatDateTime(record.auditTime) }}
        </template>
        <template v-if="column.key === 'createTime'">
          {{ formatDateTime(record.createTime) }}
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onView(record)">详情</a-button>
          <template v-if="record.status === '0'">
            <a-button type="link" size="small" @click="onEdit(record)">编辑</a-button>
            <a-button type="link" size="small" @click="onAudit(record)">审核</a-button>
            <a-button type="link" size="small" danger @click="onVoid(record)">作废</a-button>
            <a-button type="link" size="small" danger @click="onDelete(record)">删除</a-button>
          </template>
          <template v-else-if="record.status === '1'">
            <a-button type="link" size="small" @click="onUnaudit(record)">反审核</a-button>
          </template>
          <template v-else-if="record.status === '2'">
            <a-button type="link" size="small" danger @click="onDelete(record)">删除</a-button>
          </template>
        </template>
      </template>
    </a-table>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import { message, Modal } from 'ant-design-vue'
import {
  auditStockBill,
  deleteStockBill,
  listDepotOptions,
  pageStockBill,
  unauditStockBill,
  voidStockBill,
} from '@/api/warehouse/bill.js'
import { STOCK_BILL_STATUS } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import StockBillModal from './modules/StockBillModal.vue'
import StockBillDetailModal from './modules/StockBillDetailModal.vue'

const props = defineProps({
  // 默认单据类型，出库单固定 OTHER_OUT，入库单默认 PURCHASE_IN
  billType: { type: String, required: true },
  billLabel: { type: String, default: '单据' },
  // 可选单据类型：超过 1 个时列表上方出现类型筛选，新增时使用当前筛选值
  typeOptions: { type: Array, default: () => [] },
  // 销售出库单：从订单详情跳转时带入的来源订单 id
  initialSourceId: { type: [Number, String], default: null },
  // 带来源订单进入时自动打开新增弹窗
  autoOpen: { type: Boolean, default: false },
})

const data = ref([])
const loading = ref(false)
const pagination = ref({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  showTotal: (total) => `共 ${total} 条`,
})

const queryType = ref(props.billType)
const keyword = ref('')
const status = ref(undefined)
const depotId = ref(undefined)
const bizDateRange = ref(undefined)

const depotOptions = ref([])
const statusOptions = Object.keys(STOCK_BILL_STATUS).map(value => ({
  value,
  label: STOCK_BILL_STATUS[value].text,
}))

const buildQuery = () => {
  const params = {
    billType: queryType.value,
    keyword: keyword.value,
    status: status.value,
    depotId: depotId.value,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }
  if (bizDateRange.value && bizDateRange.value.length === 2) {
    params.bizDateStart = bizDateRange.value[0]
    params.bizDateEnd = bizDateRange.value[1]
  }
  return params
}

const loadData = () => {
  loading.value = true
  pageStockBill(buildQuery())
      .then(res => {
        data.value = res.data.data.records
        pagination.value.total = res.data.data.total
      })
      .catch(err => {
        console.log('库存单据列表加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
}

const loadDepotOptions = () => {
  listDepotOptions({ enabled: true })
      .then(res => {
        depotOptions.value = (res.data.data || []).map(item => ({
          value: item.id,
          label: item.depotName,
        }))
      })
      .catch(err => {
        console.log('仓库下拉加载失败', err)
      })
}

const handleTableChange = (pag) => {
  pagination.value.current = pag.current
  pagination.value.pageSize = pag.pageSize
  loadData()
}

const handleSearch = () => {
  pagination.value.current = 1
  loadData()
}

const handleReset = () => {
  queryType.value = props.billType
  keyword.value = ''
  status.value = undefined
  depotId.value = undefined
  bizDateRange.value = undefined
  handleSearch()
}

const columns = computed(() => {
  const list = [
    { title: '序号', key: 'index', width: 60, align: 'center' },
    { title: '单号', dataIndex: 'billNo', key: 'billNo', width: 170 },
    { title: '业务日期', dataIndex: 'bizDate', key: 'bizDate', width: 165 },
    { title: '仓库', dataIndex: 'depotName', key: 'depotName', width: 130 },
  ]
  if (queryType.value === 'TRANSFER') {
    list.push({ title: '调入仓', dataIndex: 'toDepotName', key: 'toDepotName', width: 130 })
  }
  if (queryType.value === 'SALES_OUT') {
    list.push({ title: '来源单号', dataIndex: 'sourceNo', key: 'sourceNo', width: 160 })
  }
  list.push(
    { title: '对方单位', dataIndex: 'partnerName', key: 'partnerName', width: 150, ellipsis: true },
    { title: '总数量', dataIndex: 'totalQty', key: 'totalQty', width: 110, align: 'right' },
    { title: '总金额', dataIndex: 'totalAmount', key: 'totalAmount', width: 120, align: 'right' },
    { title: '总成本', dataIndex: 'totalCostAmount', key: 'totalCostAmount', width: 120, align: 'right' },
    { title: '状态', dataIndex: 'status', key: 'status', width: 90, align: 'center' },
    { title: '审核时间', dataIndex: 'auditTime', key: 'auditTime', width: 165 },
    { title: '备注', dataIndex: 'remark', key: 'remark', width: 160, ellipsis: true },
    { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 165 },
    { title: '操作', key: 'action', width: 230, align: 'center' },
  )
  return list
})

const formatDateTime = (value) => {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

// ====================== 弹窗 ======================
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

const detailVisible = ref(false)
const detailId = ref(null)
const onView = (record) => {
  detailId.value = record.id
  detailVisible.value = true
}
const onDetailEdit = (id) => {
  detailVisible.value = false
  editingId.value = id
  modalVisible.value = true
}

// ====================== 状态操作 ======================
const reloadAfterRemove = () => {
  if (data.value.length === 1 && pagination.value.current > 1) {
    pagination.value.current -= 1
  }
  loadData()
}

const confirmAction = ({ title, content, okType, action, successText, movePage }) => {
  Modal.confirm({
    title,
    content,
    okText: '确定',
    cancelText: '取消',
    okType,
    onOk() {
      return action()
          .then(() => {
            message.success(successText)
            movePage ? reloadAfterRemove() : loadData()
          })
          .catch(err => {
            console.log('库存单据操作失败', err)
          })
    },
  })
}

const onAudit = (record) => {
  confirmAction({
    title: '审核确认',
    content: `确定审核「${record.billNo}」吗？审核后将更新库存。`,
    action: () => auditStockBill(record.id),
    successText: '审核成功',
  })
}
const onUnaudit = (record) => {
  confirmAction({
    title: '反审核确认',
    content: `确定反审核「${record.billNo}」吗？将冲销库存变动。`,
    action: () => unauditStockBill(record.id),
    successText: '反审核成功',
  })
}
const onVoid = (record) => {
  confirmAction({
    title: '作废确认',
    content: `确定作废「${record.billNo}」吗？作废后不可恢复。`,
    okType: 'danger',
    action: () => voidStockBill(record.id),
    successText: '作废成功',
  })
}
const onDelete = (record) => {
  confirmAction({
    title: '删除确认',
    content: `确定删除「${record.billNo}」吗？（软删除）`,
    okType: 'danger',
    action: () => deleteStockBill(record.id),
    successText: '删除成功',
    movePage: true,
  })
}

onMounted(() => {
  loadDepotOptions()
  loadData()
  if (props.autoOpen) {
    modalVisible.value = true
  }
})
</script>
<style scoped>
.head {
  margin: 10px 0;
}

.toolbar {
  margin-top: 10px;
}

.title {
  border-radius: 15px;
  overflow: visible;
}

.title :deep(.ant-table-container) {
  border-radius: 15px;
  overflow: hidden;
}

.title :deep(.ant-table-tbody > tr > td) {
  font-size: 14px;
  text-align: center;
}

.title :deep(.ant-table-tbody > tr > td:last-child) {
  white-space: nowrap;
}
</style>
