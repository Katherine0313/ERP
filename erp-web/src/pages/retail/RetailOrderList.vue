<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="零售单号" allow-clear style="width: 180px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="status" allow-clear placeholder="全部状态" style="width: 120px"
                    :options="statusOptions" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="payMethod" allow-clear placeholder="全部方式" style="width: 120px"
                    :options="payMethodOptions" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="salerId" show-search option-filter-prop="label" allow-clear placeholder="全部收银员"
                    style="width: 140px"
                    :options="salerOptions.map(item => ({ value: item.id, label: item.name }))" />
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
          <a-button type="primary" @click="onCreate">开单</a-button>
          <a-button @click="loadData">刷新</a-button>
          <a-button @click="onExport">导出</a-button>
        </a-space>
      </div>
    </div>

    <RetailOrderModal v-model:visible="modalVisible" :order-id="editingId" @saved="onSaved" />
    <RetailOrderDetailModal v-model:visible="detailVisible" :order-id="detailId" @changed="loadData"
                            @edit="onDetailEdit" @print="onPrintById" />
    <RetailOrderPrintModal v-model:visible="printVisible" :order-id="printOrderId" />

    <!-- 零售单列表 -->
    <a-table class="title" :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             :scroll="{ x: 1840 }" row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{column, record, index}">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'bizDate'">
          {{ formatDateTime(record.bizDate) }}
        </template>
        <template v-if="column.key === 'payMethod'">
          {{ RETAIL_PAY_METHOD[record.payMethod] || '-' }}
        </template>
        <template v-if="column.key === 'totalQty'">
          {{ formatQuantity(record.totalQty) }}
        </template>
        <template v-if="column.key === 'totalAmount'">
          {{ formatAmount(record.totalAmount) }}
        </template>
        <template v-if="column.key === 'discountAmount'">
          {{ formatAmount(record.discountAmount) }}
        </template>
        <template v-if="column.key === 'receivableAmount'">
          {{ formatAmount(record.receivableAmount) }}
        </template>
        <template v-if="column.key === 'paidAmount'">
          {{ formatAmount(record.paidAmount) }}
        </template>
        <template v-if="column.key === 'changeAmount'">
          {{ formatAmount(record.changeAmount) }}
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="(RETAIL_ORDER_STATUS[record.status] || {}).color || 'default'">
            {{ (RETAIL_ORDER_STATUS[record.status] || {}).text || '-' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'createTime'">
          {{ formatDateTime(record.createTime) }}
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onView(record)">详情</a-button>
          <a-button type="link" size="small" @click="onPrint(record)">打印</a-button>
          <template v-if="record.status === '0'">
            <a-button type="link" size="small" @click="onEdit(record)">编辑</a-button>
            <a-button type="link" size="small" @click="onAudit(record)">审核</a-button>
            <a-button type="link" size="small" danger @click="onVoid(record)">作废</a-button>
            <a-button type="link" size="small" danger @click="onDelete(record)">删除</a-button>
          </template>
          <template v-else-if="record.status === '1'">
            <a-button type="link" size="small" @click="onUnaudit(record)">反审核</a-button>
          </template>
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
import {
  auditRetailOrder,
  deleteRetailOrder,
  exportRetailOrder,
  pageRetailOrder,
  unauditRetailOrder,
  voidRetailOrder,
} from '@/api/retail/order.js'
import { listSaler } from '@/api/basic/saler.js'
import { RETAIL_ORDER_STATUS, RETAIL_PAY_METHOD } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import RetailOrderModal from './modules/RetailOrderModal.vue'
import RetailOrderDetailModal from './modules/RetailOrderDetailModal.vue'
import RetailOrderPrintModal from './modules/RetailOrderPrintModal.vue'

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
const status = ref(undefined)
const payMethod = ref(undefined)
const salerId = ref(undefined)
const bizDateRange = ref(undefined)

// 组装查询参数：业务日期区间拆成开始/结束两个字段；导出时不带分页
const buildQuery = (withPage = true) => {
  const params = {
    keyword: keyword.value,
    status: status.value,
    payMethod: payMethod.value,
    salerId: salerId.value,
  }
  if (withPage) {
    params.pageNum = pagination.value.current
    params.pageSize = pagination.value.pageSize
  }
  if (bizDateRange.value && bizDateRange.value.length === 2) {
    params.bizDateStart = bizDateRange.value[0].format('YYYY-MM-DD')
    params.bizDateEnd = bizDateRange.value[1].format('YYYY-MM-DD')
  }
  return params
}

// 加载零售单数据（带分页参数，只查当前页）
const loadData = () => {
  loading.value = true
  pageRetailOrder(buildQuery())
      .then(res => {
        data.value = res.data.data.records
        pagination.value.total = res.data.data.total
      })
      .catch(err => {
        message.error('网络连接超时，请检查网络后再试')
        console.log('零售单列表加载失败', err)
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
  status.value = undefined
  payMethod.value = undefined
  salerId.value = undefined
  bizDateRange.value = undefined
  handleSearch()
}

// 筛选下拉：收银员
const salerOptions = ref([])
const loadFilterOptions = () => {
  listSaler().then(res => {
    salerOptions.value = res.data.data || []
  })
}

// 表格列
const columns = [
  {
    title: '序号',
    key: 'index',
    width: 60,
    align: 'center'
  },
  {
    title: '单号',
    dataIndex: 'orderNo',
    key: 'orderNo',
    width: 170
  },
  {
    title: '业务时间',
    dataIndex: 'bizDate',
    key: 'bizDate',
    width: 165
  },
  {
    title: '收银员',
    dataIndex: 'salerName',
    key: 'salerName',
    width: 100
  },
  {
    title: '客户',
    dataIndex: 'customerName',
    key: 'customerName',
    width: 140,
    ellipsis: true
  },
  {
    title: '收款方式',
    dataIndex: 'payMethod',
    key: 'payMethod',
    width: 100,
    align: 'center'
  },
  {
    title: '件数',
    dataIndex: 'totalQty',
    key: 'totalQty',
    width: 90,
    align: 'right'
  },
  {
    title: '商品合计',
    dataIndex: 'totalAmount',
    key: 'totalAmount',
    width: 110,
    align: 'right'
  },
  {
    title: '优惠',
    dataIndex: 'discountAmount',
    key: 'discountAmount',
    width: 100,
    align: 'right'
  },
  {
    title: '应收',
    dataIndex: 'receivableAmount',
    key: 'receivableAmount',
    width: 110,
    align: 'right'
  },
  {
    title: '实收',
    dataIndex: 'paidAmount',
    key: 'paidAmount',
    width: 110,
    align: 'right'
  },
  {
    title: '找零',
    dataIndex: 'changeAmount',
    key: 'changeAmount',
    width: 90,
    align: 'right'
  },
  {
    title: '状态',
    dataIndex: 'status',
    key: 'status',
    width: 90,
    align: 'center'
  },
  {
    title: '创建时间',
    dataIndex: 'createTime',
    key: 'createTime',
    width: 165
  },
  {
    title: '操作',
    key: 'action',
    width: 320,
    align: 'center'
  },
]
const statusOptions = Object.keys(RETAIL_ORDER_STATUS).map(value => ({
  value,
  label: RETAIL_ORDER_STATUS[value].text,
}))
const payMethodOptions = Object.keys(RETAIL_PAY_METHOD).map(value => ({
  value,
  label: RETAIL_PAY_METHOD[value],
}))
// 格式化时间戳：ISO → YYYY-MM-DD HH:mm:ss
const formatDateTime = (value) => {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

// ====================== 弹窗 =====================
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

const printVisible = ref(false)
const printOrderId = ref(null)
const onPrint = (record) => {
  printOrderId.value = record.id
  printVisible.value = true
}
const onPrintById = (id) => {
  printOrderId.value = id
  printVisible.value = true
}

// 导出
const onExport = () => {
  message.loading({ content: '导出中...', key: 'retail-order-export' })
  exportRetailOrder(buildQuery(false))
      .then(res => {
        const blob = new Blob([res.data], { type: 'application/octet-stream' })
        const url = URL.createObjectURL(blob)
        const a = document.createElement('a')
        a.href = url
        a.download = `零售单_${dayjs().format('YYYYMMDDHHmmss')}.xlsx`
        a.click()
        URL.revokeObjectURL(url)
        message.success({ content: '导出成功', key: 'retail-order-export' })
      })
      .catch(() => {
        message.error({ content: '导出失败', key: 'retail-order-export' })
      })
}

// ====================== 状态操作 =====================
// 删掉当前页最后一条时回退一页，避免停在空页
const reloadAfterRemove = () => {
  if (data.value.length === 1 && pagination.value.current > 1) {
    pagination.value.current -= 1
  }
  loadData()
}
const onAudit = (record) => {
  Modal.confirm({
    title: '审核确认',
    content: `确定审核零售单「${record.orderNo}」吗？审核后将扣减库存。`,
    okText: '确定',
    cancelText: '取消',
    onOk() {
      auditRetailOrder(record.id)
          .then(() => {
            message.success('审核成功')
            loadData()
          })
          .catch(err => {
            message.error('审核失败')
            console.log('零售单审核失败', err)
          })
    },
  })
}
const onUnaudit = (record) => {
  Modal.confirm({
    title: '反审核确认',
    content: `确定反审核零售单「${record.orderNo}」吗？将回补库存。`,
    okText: '确定',
    cancelText: '取消',
    onOk() {
      unauditRetailOrder(record.id)
          .then(() => {
            message.success('反审核成功')
            loadData()
          })
          .catch(err => {
            message.error('反审核失败')
            console.log('零售单反审核失败', err)
          })
    },
  })
}
const onVoid = (record) => {
  Modal.confirm({
    title: '作废确认',
    content: `确定作废零售单「${record.orderNo}」吗？作废后不可恢复。`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      voidRetailOrder(record.id)
          .then(() => {
            message.success('作废成功')
            loadData()
          })
          .catch(err => {
            message.error('作废失败')
            console.log('零售单作废失败', err)
          })
    },
  })
}
const onDelete = (record) => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除零售单「${record.orderNo}」吗？（软删除）`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      deleteRetailOrder(record.id)
          .then(() => {
            message.success('删除成功')
            reloadAfterRemove()
          })
          .catch(err => {
            message.error('删除失败')
            console.log('零售单删除失败', err)
          })
    },
  })
}

onMounted(() => {
  loadFilterOptions()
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
