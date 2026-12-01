<script setup>
import { onMounted, ref } from 'vue'
import dayjs from 'dayjs'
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
import { useListPage } from '@/composables/useListPage.js'
import { ORDER_STATUS } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import SaleOrderModal from './modules/SaleOrderModal.vue'
import SaleOrderDetailModal from './modules/SaleOrderDetailModal.vue'

// ---------------- 列表 ----------------
function fetchPage(params) {
    const { bizDateRange, ...rest } = params
    const payload = { ...rest }
    if (bizDateRange && bizDateRange.length === 2) {
        payload.bizDateStart = bizDateRange[0].format('YYYY-MM-DD')
        payload.bizDateEnd = bizDateRange[1].format('YYYY-MM-DD')
    }
    return pageSaleOrder(payload)
}

const queryWithDefaults = {
    keyword: '',
    customerId: undefined,
    salerId: undefined,
    status: undefined,
    bizDateRange: undefined,
}
const { records, total, loading, pageNum, pageSize, query, load, handleSearch, handleReset, handlePageChange } =
    useListPage(fetchPage, queryWithDefaults)

// ---------------- 筛选下拉 ----------------
const customerOptions = ref([])
const salerOptions = ref([])

async function loadFilterOptions() {
    const [customerRes, salerRes] = await Promise.all([listCustomer(), listSaler()])
    customerOptions.value = customerRes.data.data || []
    salerOptions.value = salerRes.data.data || []
}

// ---------------- 表格列 ----------------
const columns = [
    { title: '序号', key: 'index', width: 60, align: 'center' },
    { title: '订单号', dataIndex: 'orderNo', key: 'orderNo', width: 170 },
    { title: '客户', dataIndex: 'customerName', key: 'customerName', width: 180 },
    { title: '销售员', dataIndex: 'salerName', key: 'salerName', width: 100 },
    { title: '业务日期', dataIndex: 'bizDate', key: 'bizDate', width: 110, align: 'center' },
    { title: '数量合计', dataIndex: 'totalQty', key: 'totalQty', width: 100, align: 'right' },
    { title: '不含税金额', dataIndex: 'totalAmount', key: 'totalAmount', width: 120, align: 'right' },
    { title: '税额', dataIndex: 'taxAmount', key: 'taxAmount', width: 110, align: 'right' },
    { title: '价税合计', dataIndex: 'totalTaxAmount', key: 'totalTaxAmount', width: 120, align: 'right' },
    { title: '应收总额', dataIndex: 'finalAmount', key: 'finalAmount', width: 120, align: 'right' },
    { title: '已收金额', dataIndex: 'receivedAmount', key: 'receivedAmount', width: 110, align: 'right' },
    { title: '欠款', dataIndex: 'debtAmount', key: 'debtAmount', width: 110, align: 'right' },
    { title: '状态', dataIndex: 'status', key: 'status', width: 90, align: 'center' },
    { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 165 },
    { title: '操作', key: 'action', width: 280, align: 'center' },
]

const statusOptions = Object.keys(ORDER_STATUS).map(value => ({
    value,
    label: ORDER_STATUS[value].text,
}))

function formatDate(value) {
    return value ? dayjs(value).format('YYYY-MM-DD') : '-'
}

function formatDateTime(value) {
    return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

function canUnaudit(record) {
    return record.status === '1' && record.executeStatus === '0'
}

function canVoid(record) {
    return record.status !== '2' && (record.status !== '1' || record.executeStatus === '0')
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

function onView(record) {
    detailId.value = record.id
    detailVisible.value = true
}

// ---------------- 状态操作 ----------------
function onAudit(record) {
    Modal.confirm({
        title: '审核确认',
        content: `确定审核订单「${record.orderNo}」吗？`,
        okText: '确定',
        cancelText: '取消',
        async onOk() {
            await auditSaleOrder(record.id)
            message.success('审核成功')
            await load()
        },
    })
}

function onUnaudit(record) {
    Modal.confirm({
        title: '反审核确认',
        content: `确定反审核订单「${record.orderNo}」吗？`,
        okText: '确定',
        cancelText: '取消',
        async onOk() {
            await unauditSaleOrder(record.id)
            message.success('反审核成功')
            await load()
        },
    })
}

function onVoid(record) {
    Modal.confirm({
        title: '作废确认',
        content: `确定作废订单「${record.orderNo}」吗？作废后不可恢复。`,
        okText: '确定',
        cancelText: '取消',
        okType: 'danger',
        async onOk() {
            await voidSaleOrder(record.id)
            message.success('作废成功')
            await load()
        },
    })
}

function onDelete(record) {
    Modal.confirm({
        title: '删除确认',
        content: `确定要删除订单「${record.orderNo}」吗？（软删除，可在数据库恢复）`,
        okText: '确定',
        cancelText: '取消',
        okType: 'danger',
        async onOk() {
            await deleteSaleOrder(record.id)
            message.success('删除成功')
            await load()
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
      <a-form-item label="关键字">
        <a-input
            v-model:value="query.keyword"
            placeholder="订单号 / 客户名称"
            allow-clear
            style="width: 200px"
        />
      </a-form-item>
      <a-form-item label="客户">
        <a-select
            v-model:value="query.customerId"
            show-search
            option-filter-prop="label"
            allow-clear
            placeholder="全部客户"
            style="width: 200px"
            :options="customerOptions.map(item => ({ value: item.id, label: item.name }))"
        />
      </a-form-item>
      <a-form-item label="销售员">
        <a-select
            v-model:value="query.salerId"
            show-search
            option-filter-prop="label"
            allow-clear
            placeholder="全部销售员"
            style="width: 150px"
            :options="salerOptions.map(item => ({ value: item.id, label: item.name }))"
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
      <a-form-item label="业务日期">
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
        <a-button type="primary" @click="onCreate">新增订单</a-button>
        <a-button @click="load">刷新</a-button>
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
        :scroll="{ x: 1900 }"
    >
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pageNum - 1) * pageSize + index + 1 }}
        </template>

        <template v-else-if="column.key === 'bizDate'">
          {{ formatDate(record.bizDate) }}
        </template>

        <template v-else-if="column.key === 'totalQty'">
          {{ formatQuantity(record.totalQty) }}
        </template>

        <template v-else-if="column.key === 'totalAmount'">
          {{ formatAmount(record.totalAmount) }}
        </template>

        <template v-else-if="column.key === 'taxAmount'">
          {{ formatAmount(record.taxAmount) }}
        </template>

        <template v-else-if="column.key === 'totalTaxAmount'">
          {{ formatAmount(record.totalTaxAmount) }}
        </template>

        <template v-else-if="column.key === 'finalAmount'">
          {{ formatAmount(record.finalAmount) }}
        </template>

        <template v-else-if="column.key === 'receivedAmount'">
          {{ formatAmount(record.receivedAmount) }}
        </template>

        <template v-else-if="column.key === 'debtAmount'">
          {{ formatAmount(record.debtAmount) }}
        </template>

        <template v-else-if="column.key === 'status'">
          <a-tag :color="(ORDER_STATUS[record.status] || {}).color || 'default'">
            {{ (ORDER_STATUS[record.status] || {}).text || '-' }}
          </a-tag>
        </template>

        <template v-else-if="column.key === 'createTime'">
          {{ formatDateTime(record.createTime) }}
        </template>

        <template v-else-if="column.key === 'action'">
          <a-space wrap>
            <a-button type="link" size="small" @click="onView(record)">查看</a-button>
            <a-button v-if="record.status === '0'" type="link" size="small" @click="onEdit(record)">编辑</a-button>
            <a-button v-if="record.status === '0'" type="link" size="small" @click="onAudit(record)">审核</a-button>
            <a-button v-if="canUnaudit(record)" type="link" size="small" @click="onUnaudit(record)">反审核</a-button>
            <a-button v-if="canVoid(record)" type="link" size="small" danger @click="onVoid(record)">作废</a-button>
            <a-button v-if="record.status === '0'" type="link" size="small" danger @click="onDelete(record)">删除</a-button>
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

    <SaleOrderModal
        v-model:visible="modalVisible"
        :order-id="editingId"
        @saved="onSaved"
    />
    <SaleOrderDetailModal
        v-model:visible="detailVisible"
        :order-id="detailId"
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
