<script setup>
import { onMounted, ref } from 'vue'
import dayjs from 'dayjs'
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
import { useListPage } from '@/composables/useListPage.js'
import { RETAIL_ORDER_STATUS, RETAIL_PAY_METHOD } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import RetailOrderModal from './modules/RetailOrderModal.vue'
import RetailOrderDetailModal from './modules/RetailOrderDetailModal.vue'
import RetailOrderPrintModal from './modules/RetailOrderPrintModal.vue'

// ---------------- 列表 ----------------
function fetchPage(params) {
    const { bizDateRange, ...rest } = params
    const payload = { ...rest }
    if (bizDateRange && bizDateRange.length === 2) {
        payload.bizDateStart = bizDateRange[0].format('YYYY-MM-DD')
        payload.bizDateEnd = bizDateRange[1].format('YYYY-MM-DD')
    }
    return pageRetailOrder(payload)
}

const queryWithDefaults = {
    keyword: '',
    status: undefined,
    payMethod: undefined,
    salerId: undefined,
    bizDateRange: undefined,
}
const { records, total, loading, pageNum, pageSize, query, load, handleSearch, handleReset, handlePageChange } =
    useListPage(fetchPage, queryWithDefaults)

// ---------------- 筛选下拉 ----------------
const salerOptions = ref([])

async function loadFilterOptions() {
    const res = await listSaler()
    salerOptions.value = res.data.data || []
}

// ---------------- 表格列 ----------------
const columns = [
    { title: '序号', key: 'index', width: 60, align: 'center' },
    { title: '单号', dataIndex: 'orderNo', key: 'orderNo', width: 170 },
    { title: '业务时间', dataIndex: 'bizDate', key: 'bizDate', width: 165 },
    { title: '收银员', dataIndex: 'salerName', key: 'salerName', width: 100 },
    { title: '收款方式', dataIndex: 'payMethod', key: 'payMethod', width: 100, align: 'center' },
    { title: '件数', dataIndex: 'totalQty', key: 'totalQty', width: 90, align: 'right' },
    { title: '商品合计', dataIndex: 'totalAmount', key: 'totalAmount', width: 110, align: 'right' },
    { title: '优惠', dataIndex: 'discountAmount', key: 'discountAmount', width: 100, align: 'right' },
    { title: '应收', dataIndex: 'receivableAmount', key: 'receivableAmount', width: 110, align: 'right' },
    { title: '实收', dataIndex: 'paidAmount', key: 'paidAmount', width: 110, align: 'right' },
    { title: '找零', dataIndex: 'changeAmount', key: 'changeAmount', width: 90, align: 'right' },
    { title: '状态', dataIndex: 'status', key: 'status', width: 90, align: 'center' },
    { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 165 },
    { title: '操作', key: 'action', width: 320, align: 'center' },
]

const statusOptions = Object.keys(RETAIL_ORDER_STATUS).map(value => ({
    value,
    label: RETAIL_ORDER_STATUS[value].text,
}))

const payMethodOptions = Object.keys(RETAIL_PAY_METHOD).map(value => ({
    value,
    label: RETAIL_PAY_METHOD[value],
}))

function formatDateTime(value) {
    return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

// ---------------- 弹窗 ----------------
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
    load()
}

const detailVisible = ref(false)
const detailId = ref(null)

const printVisible = ref(false)
const printOrderId = ref(null)
function onPrint(record) {
    printOrderId.value = record.id
    printVisible.value = true
}

function onExport() {
    const payload = { ...query.value }
    if (payload.bizDateRange && payload.bizDateRange.length === 2) {
        payload.bizDateStart = payload.bizDateRange[0].format('YYYY-MM-DD')
        payload.bizDateEnd = payload.bizDateRange[1].format('YYYY-MM-DD')
    }
    delete payload.bizDateRange
    message.loading({ content: '导出中...', key: 'retail-order-export' })
    exportRetailOrder(payload).then(res => {
        const blob = new Blob([res.data], { type: 'application/octet-stream' })
        const url = URL.createObjectURL(blob)
        const a = document.createElement('a')
        a.href = url
        a.download = `零售单_${dayjs().format('YYYYMMDDHHmmss')}.xlsx`
        a.click()
        URL.revokeObjectURL(url)
        message.success({ content: '导出成功', key: 'retail-order-export' })
    }).catch(() => { message.error({ content: '导出失败', key: 'retail-order-export' }) })
}

function onView(record) {
    detailId.value = record.id
    detailVisible.value = true
}

function onDetailEdit(id) {
    detailVisible.value = false
    editingId.value = id
    modalVisible.value = true
}

// ---------------- 状态操作 ----------------
async function reloadAfterRemove() {
    if (records.value.length === 1 && pageNum.value > 1) {
        pageNum.value -= 1
    }
    await load()
}

function onAudit(record) {
    Modal.confirm({
        title: '审核确认',
        content: `确定审核零售单「${record.orderNo}」吗？审核后将扣减库存。`,
        okText: '确定',
        cancelText: '取消',
        async onOk() {
            await auditRetailOrder(record.id)
            message.success('审核成功')
            await load()
        },
    })
}

function onUnaudit(record) {
    Modal.confirm({
        title: '反审核确认',
        content: `确定反审核零售单「${record.orderNo}」吗？将回补库存。`,
        okText: '确定',
        cancelText: '取消',
        async onOk() {
            await unauditRetailOrder(record.id)
            message.success('反审核成功')
            await load()
        },
    })
}

function onVoid(record) {
    Modal.confirm({
        title: '作废确认',
        content: `确定作废零售单「${record.orderNo}」吗？作废后不可恢复。`,
        okText: '确定',
        cancelText: '取消',
        okType: 'danger',
        async onOk() {
            await voidRetailOrder(record.id)
            message.success('作废成功')
            await load()
        },
    })
}

function onDelete(record) {
    Modal.confirm({
        title: '删除确认',
        content: `确定要删除零售单「${record.orderNo}」吗？（软删除）`,
        okText: '确定',
        cancelText: '取消',
        okType: 'danger',
        async onOk() {
            await deleteRetailOrder(record.id)
            message.success('删除成功')
            await reloadAfterRemove()
        },
    })
}

onMounted(() => {
    loadFilterOptions()
    load()
})
</script>

<template>
  <a-card :bordered="false">
    <!-- 查询区 -->
    <a-form :model="query" layout="inline" @finish="handleSearch">
      <a-form-item label="单号">
        <a-input
            v-model:value="query.keyword"
            placeholder="零售单号"
            allow-clear
            style="width: 180px"
        />
      </a-form-item>
      <a-form-item label="状态">
        <a-select
            v-model:value="query.status"
            allow-clear
            placeholder="全部状态"
            style="width: 120px"
            :options="statusOptions"
        />
      </a-form-item>
      <a-form-item label="收款方式">
        <a-select
            v-model:value="query.payMethod"
            allow-clear
            placeholder="全部方式"
            style="width: 120px"
            :options="payMethodOptions"
        />
      </a-form-item>
      <a-form-item label="收银员">
        <a-select
            v-model:value="query.salerId"
            show-search
            option-filter-prop="label"
            allow-clear
            placeholder="全部收银员"
            style="width: 140px"
            :options="salerOptions.map(item => ({ value: item.id, label: item.name }))"
        />
      </a-form-item>
      <a-form-item label="业务时间">
        <a-range-picker v-model:value="query.bizDateRange" style="width: 240px" />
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
        <a-button type="primary" @click="onCreate">开单</a-button>
        <a-button @click="load">刷新</a-button>
        <a-button @click="onExport">导出</a-button>
      </a-space>
    </div>

    <!-- 表格 -->
    <a-table
        :columns="columns"
        :data-source="records"
        :loading="loading"
        :pagination="false"
        row-key="id"
        size="middle"
        bordered
        :scroll="{ x: 1700 }"
    >
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pageNum - 1) * pageSize + index + 1 }}
        </template>

        <template v-else-if="column.key === 'bizDate'">
          {{ formatDateTime(record.bizDate) }}
        </template>

        <template v-else-if="column.key === 'payMethod'">
          {{ RETAIL_PAY_METHOD[record.payMethod] || '-' }}
        </template>

        <template v-else-if="column.key === 'totalQty'">
          {{ formatQuantity(record.totalQty) }}
        </template>

        <template v-else-if="column.key === 'totalAmount'">
          {{ formatAmount(record.totalAmount) }}
        </template>

        <template v-else-if="column.key === 'discountAmount'">
          {{ formatAmount(record.discountAmount) }}
        </template>

        <template v-else-if="column.key === 'receivableAmount'">
          {{ formatAmount(record.receivableAmount) }}
        </template>

        <template v-else-if="column.key === 'paidAmount'">
          {{ formatAmount(record.paidAmount) }}
        </template>

        <template v-else-if="column.key === 'changeAmount'">
          {{ formatAmount(record.changeAmount) }}
        </template>

        <template v-else-if="column.key === 'status'">
          <a-tag :color="(RETAIL_ORDER_STATUS[record.status] || {}).color || 'default'">
            {{ (RETAIL_ORDER_STATUS[record.status] || {}).text || '-' }}
          </a-tag>
        </template>

        <template v-else-if="column.key === 'createTime'">
          {{ formatDateTime(record.createTime) }}
        </template>

        <template v-else-if="column.key === 'action'">
          <a-space wrap>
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

    <RetailOrderModal
        v-model:visible="modalVisible"
        :order-id="editingId"
        @saved="onSaved"
    />
    <RetailOrderDetailModal
        v-model:visible="detailVisible"
        :order-id="detailId"
        @changed="load"
        @edit="onDetailEdit"
        @print="(id) => { printOrderId = id; printVisible = true }"
    />
    <RetailOrderPrintModal
        v-model:visible="printVisible"
        :order-id="printOrderId"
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
</style>
