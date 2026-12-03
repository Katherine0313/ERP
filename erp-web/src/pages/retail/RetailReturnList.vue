<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="退货单号/原单号" allow-clear style="width: 200px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="status" :options="statusOptions" allow-clear placeholder="全部" style="width: 120px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="refundMethod" :options="refundMethodOptions" allow-clear placeholder="全部"
                    style="width: 120px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="salerId" :options="salerOptions.map(s => ({ value: s.id, label: s.name }))"
                    allow-clear placeholder="全部" style="width: 150px" />
        </a-form-item>
        <a-form-item>
          <a-range-picker v-model:value="bizDateRange" value-format="YYYY-MM-DD" />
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
          <a-button type="primary" @click="onCreate">退款开单</a-button>
          <a-button @click="loadData">刷新</a-button>
          <a-button @click="onExport">导出</a-button>
        </a-space>
      </div>
    </div>

    <RetailReturnModal v-model:visible="modalVisible" :return-id="editingId" @saved="onSaved" />
    <RetailReturnDetailModal v-model:visible="detailVisible" :return-id="detailId" @edit="onDetailEdit"
                             @saved="loadData" @print="onPrintById" />
    <RetailReturnPrintModal v-model:visible="printVisible" :return-id="printReturnId" />

    <!-- 零售退货单列表 -->
    <a-table class="title" :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             :row-class-name="(r) => r.status === '2' ? 'void-row' : ''" row-key="id" size="middle" bordered
             @change="handleTableChange">
      <template #bodyCell="{column, record, index}">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.dataIndex === 'status'">
          <a-tag :color="tagOf(RETAIL_RETURN_STATUS, record.status).color">
            {{ tagOf(RETAIL_RETURN_STATUS, record.status).text }}
          </a-tag>
        </template>
        <template v-if="column.dataIndex === 'refundMethod'">
          {{ refundLabel(record.refundMethod) }}
        </template>
        <template v-if="['totalAmount', 'discountAmount', 'refundAmount'].includes(column.dataIndex)">
          {{ fmtAmt(record[column.dataIndex]) }}
        </template>
        <template v-if="column.dataIndex === 'totalQty'">
          {{ fmtNum(record.totalQty) }}
        </template>
        <template v-if="['bizDate', 'refundTime'].includes(column.dataIndex)">
          {{ fmtDT(record[column.dataIndex]) }}
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="onView(record)">详情</a-button>
          <a-button type="link" size="small" @click="onPrint(record)">打印</a-button>
          <a-button v-if="record.status === '0'" type="link" size="small" @click="onEdit(record)">编辑</a-button>
          <a-button v-if="record.status === '0'" type="link" size="small" @click="onAudit(record)">审核</a-button>
          <a-button v-if="record.status === '1'" type="link" size="small" @click="onUnaudit(record)">反审核</a-button>
          <a-button v-if="record.status === '0'" type="link" size="small" danger @click="onVoid(record)">作废</a-button>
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
  auditRetailReturn,
  deleteRetailReturn,
  exportRetailReturn,
  pageRetailReturn,
  unauditRetailReturn,
  voidRetailReturn,
} from '@/api/retail/return.js'
import { listSaler } from '@/api/basic/saler.js'
import { RETAIL_RETURN_STATUS, RETAIL_REFUND_METHOD } from '@/utils/dict.js'
import RetailReturnModal from './modules/RetailReturnModal.vue'
import RetailReturnDetailModal from './modules/RetailReturnDetailModal.vue'
import RetailReturnPrintModal from './modules/RetailReturnPrintModal.vue'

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
const refundMethod = ref(undefined)
const salerId = ref(undefined)
const bizDateRange = ref(undefined)

// 日期格式化：兼容 dayjs 对象和 value-format 产出的字符串
const formatDay = (value) => (value && value.format ? value.format('YYYY-MM-DD') : value)

// 组装查询参数：业务日期区间拆成开始/结束两个字段；导出时不带分页
const buildQuery = (withPage = true) => {
  const params = {
    keyword: keyword.value,
    status: status.value,
    refundMethod: refundMethod.value,
    salerId: salerId.value,
  }
  if (withPage) {
    params.pageNum = pagination.value.current
    params.pageSize = pagination.value.pageSize
  }
  if (bizDateRange.value && bizDateRange.value.length === 2) {
    params.bizDateStart = formatDay(bizDateRange.value[0])
    params.bizDateEnd = formatDay(bizDateRange.value[1])
  }
  return params
}

// 加载退货单数据（带分页参数，只查当前页）
const loadData = () => {
  loading.value = true
  pageRetailReturn(buildQuery())
      .then(res => {
        data.value = res.data.data.records
        pagination.value.total = res.data.data.total
      })
      .catch(err => {
        message.error('网络连接超时，请检查网络后再试')
        console.log('零售退货单列表加载失败', err)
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
  refundMethod.value = undefined
  salerId.value = undefined
  bizDateRange.value = undefined
  handleSearch()
}

// 筛选下拉：经办人
const salerOptions = ref([])
const loadFilterOptions = () => {
  listSaler().then(res => {
    salerOptions.value = res.data.data || []
  })
}

const statusOptions = Object.keys(RETAIL_RETURN_STATUS).map(value => ({
  value,
  label: RETAIL_RETURN_STATUS[value].text,
}))
const refundMethodOptions = Object.keys(RETAIL_REFUND_METHOD).map(value => ({
  value,
  label: RETAIL_REFUND_METHOD[value],
}))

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
    title: '原零售单号',
    dataIndex: 'sourceOrderNo',
    key: 'sourceOrderNo',
    width: 170
  },
  {
    title: '业务时间',
    dataIndex: 'bizDate',
    key: 'bizDate',
    width: 165
  },
  {
    title: '经办人',
    dataIndex: 'salerName',
    key: 'salerName',
    width: 100
  },
  {
    title: '退款方式',
    dataIndex: 'refundMethod',
    key: 'refundMethod',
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
    title: '应退',
    dataIndex: 'totalAmount',
    key: 'totalAmount',
    width: 110,
    align: 'right'
  },
  {
    title: '优惠冲减',
    dataIndex: 'discountAmount',
    key: 'discountAmount',
    width: 110,
    align: 'right'
  },
  {
    title: '实退',
    dataIndex: 'refundAmount',
    key: 'refundAmount',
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
    title: '退款时间',
    dataIndex: 'refundTime',
    key: 'refundTime',
    width: 165
  },
  {
    title: '操作',
    key: 'action',
    width: 260,
    align: 'center'
  },
]

// 格式化函数
const fmtAmt = (v) => (v == null ? '-' : Number(v).toFixed(2))
const fmtNum = (v) => (v == null ? '-' : Number(v).toFixed(4))
const fmtDT = (v) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-')
const tagOf = (dict, v) => (dict[v] ? dict[v] : { text: v, color: 'default' })
const refundLabel = (v) => RETAIL_REFUND_METHOD[v] || v || '-'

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
const printReturnId = ref(null)
const onPrint = (record) => {
  printReturnId.value = record.id
  printVisible.value = true
}
const onPrintById = (id) => {
  printReturnId.value = id
  printVisible.value = true
}

// 导出
const onExport = () => {
  message.loading({ content: '导出中...', key: 'retail-return-export' })
  exportRetailReturn(buildQuery(false))
      .then(res => {
        const blob = new Blob([res.data], { type: 'application/octet-stream' })
        const url = URL.createObjectURL(blob)
        const a = document.createElement('a')
        a.href = url
        a.download = `零售退货_${dayjs().format('YYYYMMDDHHmmss')}.xlsx`
        a.click()
        URL.revokeObjectURL(url)
        message.success({ content: '导出成功', key: 'retail-return-export' })
      })
      .catch(() => {
        message.error({ content: '导出失败', key: 'retail-return-export' })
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
    content: `确定审核退货单「${record.returnNo}」吗？审核后将回补库存。`,
    okText: '确定',
    cancelText: '取消',
    onOk() {
      auditRetailReturn(record.id)
          .then(() => {
            message.success('审核成功')
            loadData()
          })
          .catch(err => {
            message.error('审核失败')
            console.log('零售退货单审核失败', err)
          })
    },
  })
}
const onUnaudit = (record) => {
  Modal.confirm({
    title: '反审核确认',
    content: `确定反审核退货单「${record.returnNo}」吗？将扣回库存。`,
    okText: '确定',
    cancelText: '取消',
    onOk() {
      unauditRetailReturn(record.id)
          .then(() => {
            message.success('反审核成功')
            loadData()
          })
          .catch(err => {
            message.error('反审核失败')
            console.log('零售退货单反审核失败', err)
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
      voidRetailReturn(record.id)
          .then(() => {
            message.success('作废成功')
            loadData()
          })
          .catch(err => {
            message.error('作废失败')
            console.log('零售退货单作废失败', err)
          })
    },
  })
}
const onDelete = (record) => {
  Modal.confirm({
    title: '删除确认',
    content: `确定删除退货单「${record.returnNo}」吗？（软删除）`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      deleteRetailReturn(record.id)
          .then(() => {
            message.success('删除成功')
            reloadAfterRemove()
          })
          .catch(err => {
            message.error('删除失败')
            console.log('零售退货单删除失败', err)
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

:deep(.void-row) {
  color: #999;
}
</style>
