<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="search" placeholder="退货单号 / 源订单号 / 客户" allow-clear style="width: 220px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="customerId" show-search option-filter-prop="label" allow-clear placeholder="全部客户"
                    style="width: 200px"
                    :options="customerOptions.map(item => ({ value: item.id, label: item.name }))" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="status" allow-clear placeholder="全部状态" style="width: 120px" :options="statusOptions" />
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
          <a-button type="primary" @click="onCreate">新增退货单</a-button>
          <a-button :loading="exporting" @click="onExport">导出</a-button>
          <a-button @click="loadData">刷新</a-button>
        </a-space>
      </div>
    </div>

    <!-- 新增 / 编辑弹窗（子组件） -->
    <SaleReturnModal v-model:visible="modalVisible" :return-id="editingId" @saved="onSaved" />
    <!-- 打印弹窗（子组件） -->
    <SaleReturnPrintModal v-model:visible="printVisible" :return-id="printId" />

    <!-- 退货单列表 -->
    <a-table class="title" :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             :scroll="{ x: 1850 }" row-key="id" size="middle" bordered @change="handleTableChange">
      <!-- 操作列的插槽 -->
      <template #bodyCell="{column, record, index}">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'sourceType'">
          {{ RETURN_SOURCE_TYPE[record.sourceType] || record.sourceType || '-' }}
        </template>
        <template v-if="column.key === 'bizDate'">
          {{ formatDate(record.bizDate) }}
        </template>
        <template v-if="column.key === 'totalQty'">
          {{ formatQuantity(record.totalQty) }}
        </template>
        <template v-if="column.key === 'totalTaxAmount'">
          {{ formatAmount(record.totalTaxAmount) }}
        </template>
        <template v-if="column.key === 'discountAmount'">
          {{ formatAmount(record.discountAmount) }}
        </template>
        <template v-if="column.key === 'feeAmount'">
          {{ formatAmount(record.feeAmount) }}
        </template>
        <template v-if="column.key === 'finalAmount'">
          {{ formatAmount(record.finalAmount) }}
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="(RETURN_STATUS[record.status] || {}).color || 'default'">
            {{ (RETURN_STATUS[record.status] || {}).text || '-' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'createTime'">
          {{ formatDateTime(record.createTime) }}
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onPrint(record)">打印</a-button>
          <a-button v-if="record.status === '0' && record.sourceType !== 'ECOMMERCE'" type="link" size="small"
                    @click="onEdit(record)">编辑
          </a-button>
          <a-button v-if="record.status === '0'" type="link" size="small" @click="onAudit(record)">审核</a-button>
          <a-button v-if="record.status === '1'" type="link" size="small" danger @click="onVoid(record)">作废</a-button>
          <a-button v-if="record.status === '0'" type="link" size="small" danger @click="handleDelete(record)">删除</a-button>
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
  auditSaleReturn,
  deleteSaleReturn,
  exportSaleReturn,
  pageSaleReturn,
  voidSaleReturn,
} from '@/api/sale/return.js'
import { listCustomer } from '@/api/basic/customer.js'
import { RETURN_SOURCE_TYPE, RETURN_STATUS } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import SaleReturnModal from './modules/SaleReturnModal.vue'
import SaleReturnPrintModal from './modules/SaleReturnPrintModal.vue'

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
const search = ref('')
const customerId = ref(undefined)
const status = ref(undefined)
const bizDateRange = ref(undefined)

// 组装查询参数：业务日期区间拆成开始/结束两个字段；导出时不带分页
const buildQuery = (withPage = true) => {
  const params = {
    keyword: search.value,
    customerId: customerId.value,
    status: status.value,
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

// 加载退货单数据（带分页参数，只查当前页）
const loadData = () => {
  loading.value = true
  pageSaleReturn(buildQuery())
      .then(res => {
        data.value = res.data.data.records
        pagination.value.total = res.data.data.total
      })
      .catch(err => {
        message.error('网络连接超时，请检查网络后再试')
        console.log('退货单列表加载失败', err)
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

// 搜索事件：重置回第一页再查，避免带着旧页码查空页
const handleSearch = () => {
  pagination.value.current = 1
  loadData()
}
// 重置事件：清空查询条件并回到第一页
const handleReset = () => {
  search.value = ''
  customerId.value = undefined
  status.value = undefined
  bizDateRange.value = undefined
  handleSearch()
}

// 客户下拉选项是静态字典，只需加载一次
const customerOptions = ref([])
onMounted(() => {
  listCustomer().then(res => {
    customerOptions.value = res.data.data || []
  })
  loadData()
})

const statusOptions = Object.keys(RETURN_STATUS).map(value => ({
  value,
  label: RETURN_STATUS[value].text,
}))
// 格式化日期：ISO → YYYY-MM-DD
const formatDate = (value) => {
  return value ? dayjs(value).format('YYYY-MM-DD') : '-'
}
// 格式化时间戳：ISO → YYYY-MM-DD HH:mm:ss
const formatDateTime = (value) => {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

const columns = [
  {
    title: '序号',
    key: 'index',
    width: 60,
    align: 'center'
  },
  {
    title: '退货单号',
    dataIndex: 'returnNo',
    key: 'returnNo',
    width: 170
  },
  {
    title: '来源',
    dataIndex: 'sourceType',
    key: 'sourceType',
    width: 90,
    align: 'center'
  },
  {
    title: '源订单号',
    dataIndex: 'sourceOrderNo',
    key: 'sourceOrderNo',
    width: 170
  },
  {
    title: '客户',
    dataIndex: 'customerName',
    key: 'customerName',
    width: 170
  },
  {
    title: '销售员',
    dataIndex: 'salerName',
    key: 'salerName',
    width: 90
  },
  {
    title: '业务日期',
    dataIndex: 'bizDate',
    key: 'bizDate',
    width: 110,
    align: 'center'
  },
  {
    title: '退货数量',
    dataIndex: 'totalQty',
    key: 'totalQty',
    width: 100,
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
    title: '优惠',
    dataIndex: 'discountAmount',
    key: 'discountAmount',
    width: 110,
    align: 'right'
  },
  {
    title: '退还费用',
    dataIndex: 'feeAmount',
    key: 'feeAmount',
    width: 110,
    align: 'right'
  },
  {
    title: '应退合计',
    dataIndex: 'finalAmount',
    key: 'finalAmount',
    width: 120,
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
    width: 260,
    align: 'center'
  },
]

// ====================== 新增 / 编辑弹窗 =====================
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

// ====================== 打印弹窗 =====================
const printVisible = ref(false)
const printId = ref(null)
const onPrint = (record) => {
  printId.value = record.id
  printVisible.value = true
}

// ====================== 审核 / 作废 / 删除 =====================
const onAudit = (record) => {
  Modal.confirm({
    title: '审核确认',
    content: `确定审核退货单「${record.returnNo}」吗？审核后将占用源订单可退数量。`,
    okText: '确定',
    cancelText: '取消',
    onOk() {
      auditSaleReturn(record.id)
          .then(() => {
            message.success('审核成功')
            loadData()
          })
          .catch(err => {
            message.error('审核失败')
            console.log('退货单审核失败', err)
          })
    },
  })
}
const onVoid = (record) => {
  Modal.confirm({
    title: '作废确认',
    content: `确定作废退货单「${record.returnNo}」吗？作废后不可恢复。`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      voidSaleReturn(record.id)
          .then(() => {
            message.success('作废成功')
            loadData()
          })
          .catch(err => {
            message.error('作废失败')
            console.log('退货单作废失败', err)
          })
    },
  })
}
const handleDelete = (record) => {
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除退货单「${record.returnNo}」吗？（软删除，可在数据库恢复）`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      deleteSaleReturn(record.id)
          .then(() => {
            message.success('删除成功')
            loadData()
          })
          .catch(err => {
            message.error('删除失败')
            console.log('退货单删除失败', err)
          })
    },
  })
}

// ====================== 导出 =====================
const exporting = ref(false)
const onExport = () => {
  exporting.value = true
  exportSaleReturn(buildQuery(false))
      .then(res => {
        const blob = new Blob([res.data], {
          type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
        })
        let fileName = `销售退货_${dayjs().format('YYYYMMDDHHmmss')}.xlsx`
        const disposition = res.headers['content-disposition'] || ''
        const matched = /filename\*=UTF-8''([^;]+)/i.exec(disposition)
        if (matched) {
          fileName = decodeURIComponent(matched[1])
        }
        const url = URL.createObjectURL(blob)
        const link = document.createElement('a')
        link.href = url
        link.download = fileName
        document.body.appendChild(link)
        link.click()
        document.body.removeChild(link)
        URL.revokeObjectURL(url)
      })
      .catch(err => {
        message.error('导出失败')
        console.log('退货单导出失败', err)
      })
      .finally(() => {
        exporting.value = false
      })
}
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
