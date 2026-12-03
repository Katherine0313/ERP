<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="订单号 / 客户名称" allow-clear style="width: 200px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="customerId" show-search option-filter-prop="label" allow-clear placeholder="全部客户"
                    style="width: 200px"
                    :options="customerOptions.map(item => ({ value: item.id, label: item.name }))" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="salerId" show-search option-filter-prop="label" allow-clear placeholder="全部销售员"
                    style="width: 150px"
                    :options="salerOptions.map(item => ({ value: item.id, label: item.name }))" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="status" allow-clear placeholder="全部状态" style="width: 120px"
                    :options="statusOptions" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="channel" allow-clear placeholder="全部渠道" style="width: 120px"
                    :options="ORDER_CHANNEL.map(item => ({ value: item.value, label: item.label }))" />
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
          <a-button type="primary" @click="onCreate">新增订单</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <SaleOrderModal v-model:visible="modalVisible" :order-id="editingId" @saved="onSaved" />
    <SaleOrderDetailModal v-model:visible="detailVisible" :order-id="detailId" />

    <!-- 销售订单列表 -->
    <a-table class="title" :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             :scroll="{ x: 2000 }" row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{column, record, index}">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'orderNo'">
          <div>{{ record.orderNo }}</div>
          <div v-if="record.channelOrderNo" style="color: #999; font-size: 12px">
            {{ record.channelOrderNo }}
          </div>
        </template>
        <template v-if="column.key === 'channel'">
          <a-tag :color="colorOf(ORDER_CHANNEL, record.channel)">
            {{ labelOf(ORDER_CHANNEL, record.channel) }}
          </a-tag>
        </template>
        <template v-if="column.key === 'bizDate'">
          {{ formatDate(record.bizDate) }}
        </template>
        <template v-if="column.key === 'totalQty'">
          {{ formatQuantity(record.totalQty) }}
        </template>
        <template v-if="column.key === 'totalAmount'">
          {{ formatAmount(record.totalAmount) }}
        </template>
        <template v-if="column.key === 'taxAmount'">
          {{ formatAmount(record.taxAmount) }}
        </template>
        <template v-if="column.key === 'totalTaxAmount'">
          {{ formatAmount(record.totalTaxAmount) }}
        </template>
        <template v-if="column.key === 'finalAmount'">
          {{ formatAmount(record.finalAmount) }}
        </template>
        <template v-if="column.key === 'receivedAmount'">
          {{ formatAmount(record.receivedAmount) }}
        </template>
        <template v-if="column.key === 'debtAmount'">
          {{ formatAmount(record.debtAmount) }}
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="(ORDER_STATUS[record.status] || {}).color || 'default'">
            {{ (ORDER_STATUS[record.status] || {}).text || '-' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'createTime'">
          {{ formatDateTime(record.createTime) }}
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onView(record)">查看</a-button>
          <a-button v-if="record.status === '0'" type="link" size="small" @click="onEdit(record)">编辑</a-button>
          <a-button v-if="record.status === '0'" type="link" size="small" @click="onAudit(record)">审核</a-button>
          <a-button v-if="canUnaudit(record)" type="link" size="small" @click="onUnaudit(record)">反审核</a-button>
          <a-button v-if="canVoid(record)" type="link" size="small" danger @click="onVoid(record)">作废</a-button>
          <a-button v-if="record.status === '0'" type="link" size="small" danger @click="onDelete(record)">删除</a-button>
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
  auditSaleOrder,
  deleteSaleOrder,
  pageSaleOrder,
  unauditSaleOrder,
  voidSaleOrder,
} from '@/api/sale/order.js'
import { listCustomer } from '@/api/basic/customer.js'
import { listSaler } from '@/api/basic/saler.js'
import { ORDER_CHANNEL, ORDER_STATUS, colorOf, labelOf } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import SaleOrderModal from './modules/SaleOrderModal.vue'
import SaleOrderDetailModal from './modules/SaleOrderDetailModal.vue'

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
const customerId = ref(undefined)
const salerId = ref(undefined)
const status = ref(undefined)
const channel = ref(undefined)
const bizDateRange = ref(undefined)

// 组装查询参数：业务日期区间拆成开始/结束两个字段
const buildQuery = () => {
  const params = {
    keyword: keyword.value,
    customerId: customerId.value,
    salerId: salerId.value,
    status: status.value,
    channel: channel.value,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }
  if (bizDateRange.value && bizDateRange.value.length === 2) {
    params.bizDateStart = bizDateRange.value[0].format('YYYY-MM-DD')
    params.bizDateEnd = bizDateRange.value[1].format('YYYY-MM-DD')
  }
  return params
}

// 加载销售订单数据（带分页参数，只查当前页）
const loadData = () => {
  loading.value = true
  pageSaleOrder(buildQuery())
      .then(res => {
        data.value = res.data.data.records
        pagination.value.total = res.data.data.total
      })
      .catch(err => {
        message.error('网络连接超时，请检查网络后再试')
        console.log('销售订单列表加载失败', err)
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
  customerId.value = undefined
  salerId.value = undefined
  status.value = undefined
  channel.value = undefined
  bizDateRange.value = undefined
  handleSearch()
}

// 筛选下拉：客户 / 销售员
const customerOptions = ref([])
const salerOptions = ref([])
const loadFilterOptions = () => {
  Promise.all([listCustomer(), listSaler()])
      .then(([customerRes, salerRes]) => {
        customerOptions.value = customerRes.data.data || []
        salerOptions.value = salerRes.data.data || []
      })
      .catch(err => {
        console.log('筛选下拉加载失败', err)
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
    title: '订单号',
    dataIndex: 'orderNo',
    key: 'orderNo',
    width: 170
  },
  {
    title: '客户',
    dataIndex: 'customerName',
    key: 'customerName',
    width: 180
  },
  {
    title: '渠道',
    dataIndex: 'channel',
    key: 'channel',
    width: 90,
    align: 'center'
  },
  {
    title: '销售员',
    dataIndex: 'salerName',
    key: 'salerName',
    width: 100
  },
  {
    title: '业务日期',
    dataIndex: 'bizDate',
    key: 'bizDate',
    width: 110,
    align: 'center'
  },
  {
    title: '数量合计',
    dataIndex: 'totalQty',
    key: 'totalQty',
    width: 100,
    align: 'right'
  },
  {
    title: '不含税金额',
    dataIndex: 'totalAmount',
    key: 'totalAmount',
    width: 120,
    align: 'right'
  },
  {
    title: '税额',
    dataIndex: 'taxAmount',
    key: 'taxAmount',
    width: 110,
    align: 'right'
  },
  {
    title: '价税合计',
    dataIndex: 'totalTaxAmount',
    key: 'totalTaxAmount',
    width: 120,
    align: 'right'
  },
  {
    title: '应收总额',
    dataIndex: 'finalAmount',
    key: 'finalAmount',
    width: 120,
    align: 'right'
  },
  {
    title: '已收金额',
    dataIndex: 'receivedAmount',
    key: 'receivedAmount',
    width: 110,
    align: 'right'
  },
  {
    title: '欠款',
    dataIndex: 'debtAmount',
    key: 'debtAmount',
    width: 110,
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
    width: 280,
    align: 'center'
  },
]
const statusOptions = Object.keys(ORDER_STATUS).map(value => ({
  value,
  label: ORDER_STATUS[value].text,
}))
// 格式化日期 / 时间戳
const formatDate = (value) => (value ? dayjs(value).format('YYYY-MM-DD') : '-')
const formatDateTime = (value) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-')
// 操作权限判断
const canUnaudit = (record) => record.status === '1' && record.executeStatus === '0'
const canVoid = (record) => record.status !== '2' && (record.status !== '1' || record.executeStatus === '0')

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

// ====================== 状态操作 =====================
const onAudit = (record) => {
  Modal.confirm({
    title: '审核确认',
    content: `确定审核订单「${record.orderNo}」吗？`,
    okText: '确定',
    cancelText: '取消',
    onOk() {
      auditSaleOrder(record.id)
          .then(() => {
            message.success('审核成功')
            loadData()
          })
          .catch(err => {
            message.error('审核失败')
            console.log('销售订单审核失败', err)
          })
    },
  })
}
const onUnaudit = (record) => {
  Modal.confirm({
    title: '反审核确认',
    content: `确定反审核订单「${record.orderNo}」吗？`,
    okText: '确定',
    cancelText: '取消',
    onOk() {
      unauditSaleOrder(record.id)
          .then(() => {
            message.success('反审核成功')
            loadData()
          })
          .catch(err => {
            message.error('反审核失败')
            console.log('销售订单反审核失败', err)
          })
    },
  })
}
const onVoid = (record) => {
  Modal.confirm({
    title: '作废确认',
    content: `确定作废订单「${record.orderNo}」吗？作废后不可恢复。`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      voidSaleOrder(record.id)
          .then(() => {
            message.success('作废成功')
            loadData()
          })
          .catch(err => {
            message.error('作废失败')
            console.log('销售订单作废失败', err)
          })
    },
  })
}
const onDelete = (record) => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除订单「${record.orderNo}」吗？（软删除，可在数据库恢复）`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      deleteSaleOrder(record.id)
          .then(() => {
            message.success('删除成功')
            loadData()
          })
          .catch(err => {
            message.error('删除失败')
            console.log('销售订单删除失败', err)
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
