<script setup>
import { onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import { message, Modal } from 'ant-design-vue'
import {
    auditSaleReturn,
    deleteSaleReturn,
    exportSaleReturn,
    pageSaleReturn,
    voidSaleReturn,
} from '@/api/sale/return.js'
import { listCustomer } from '@/api/basic/customer.js'
import { useListPage } from '@/composables/useListPage.js'
import { RETURN_SOURCE_TYPE, RETURN_STATUS } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import SaleReturnModal from './modules/SaleReturnModal.vue'
import SaleReturnPrintModal from './modules/SaleReturnPrintModal.vue'

function buildQuery(params) {
    const { bizDateRange, ...rest } = params
    const payload = { ...rest }
    if (bizDateRange && bizDateRange.length === 2) {
        payload.bizDateStart = bizDateRange[0].format('YYYY-MM-DD')
        payload.bizDateEnd = bizDateRange[1].format('YYYY-MM-DD')
    }
    return payload
}

function fetchPage(params) {
    return pageSaleReturn(buildQuery(params))
}

const queryWithDefaults = {
    keyword: '',
    customerId: undefined,
    status: undefined,
    bizDateRange: undefined,
}
const { records, total, loading, pageNum, pageSize, query, load, handleSearch, handleReset, handlePageChange } =
    useListPage(fetchPage, queryWithDefaults)

const customerOptions = ref([])
const exporting = ref(false)

async function loadFilterOptions() {
    const res = await listCustomer()
    customerOptions.value = res.data.data || []
}

const columns = [
    { title: '序号', key: 'index', width: 60, align: 'center' },
    { title: '退货单号', dataIndex: 'returnNo', key: 'returnNo', width: 170 },
    { title: '来源', dataIndex: 'sourceType', key: 'sourceType', width: 90, align: 'center' },
    { title: '源订单号', dataIndex: 'sourceOrderNo', key: 'sourceOrderNo', width: 170 },
    { title: '客户', dataIndex: 'customerName', key: 'customerName', width: 170 },
    { title: '销售员', dataIndex: 'salerName', key: 'salerName', width: 90 },
    { title: '业务日期', dataIndex: 'bizDate', key: 'bizDate', width: 110, align: 'center' },
    { title: '退货数量', dataIndex: 'totalQty', key: 'totalQty', width: 100, align: 'right' },
    { title: '价税合计', dataIndex: 'totalTaxAmount', key: 'totalTaxAmount', width: 120, align: 'right' },
    { title: '优惠', dataIndex: 'discountAmount', key: 'discountAmount', width: 110, align: 'right' },
    { title: '退还费用', dataIndex: 'feeAmount', key: 'feeAmount', width: 110, align: 'right' },
    { title: '应退合计', dataIndex: 'finalAmount', key: 'finalAmount', width: 120, align: 'right' },
    { title: '状态', dataIndex: 'status', key: 'status', width: 90, align: 'center' },
    { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 165 },
    { title: '操作', key: 'action', width: 260, align: 'center' },
]

const statusOptions = Object.keys(RETURN_STATUS).map(value => ({
    value,
    label: RETURN_STATUS[value].text,
}))

function formatDate(value) {
    return value ? dayjs(value).format('YYYY-MM-DD') : '-'
}

function formatDateTime(value) {
    return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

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

const printVisible = ref(false)
const printId = ref(null)

function onPrint(record) {
    printId.value = record.id
    printVisible.value = true
}

function onAudit(record) {
    Modal.confirm({
        title: '审核确认',
        content: `确定审核退货单「${record.returnNo}」吗？审核后将占用源订单可退数量。`,
        okText: '确定',
        cancelText: '取消',
        async onOk() {
            await auditSaleReturn(record.id)
            message.success('审核成功')
            await load()
        },
    })
}

function onVoid(record) {
    Modal.confirm({
        title: '作废确认',
        content: `确定作废退货单「${record.returnNo}」吗？作废后不可恢复。`,
        okText: '确定',
        cancelText: '取消',
        okType: 'danger',
        async onOk() {
            await voidSaleReturn(record.id)
            message.success('作废成功')
            await load()
        },
    })
}

function onDelete(record) {
    Modal.confirm({
        title: '删除确认',
        content: `确定要删除退货单「${record.returnNo}」吗？（软删除，可在数据库恢复）`,
        okText: '确定',
        cancelText: '取消',
        okType: 'danger',
        async onOk() {
            await deleteSaleReturn(record.id)
            message.success('删除成功')
            await load()
        },
    })
}

async function onExport() {
    exporting.value = true
    try {
        const res = await exportSaleReturn(buildQuery({ ...query }))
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
    } finally {
        exporting.value = false
    }
}

onMounted(() => {
    loadFilterOptions()
    load()
})
</script>

<template>
  <a-card :bordered="false">
    <a-form :model="query" layout="inline" @finish="handleSearch">
      <a-form-item label="关键字">
        <a-input
            v-model:value="query.keyword"
            placeholder="退货单号 / 源订单号 / 客户"
            allow-clear
            style="width: 220px"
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

    <div class="toolbar">
      <a-space wrap>
        <a-button type="primary" @click="onCreate">新增退货单</a-button>
        <a-button :loading="exporting" @click="onExport">导出</a-button>
        <a-button @click="load">刷新</a-button>
      </a-space>
    </div>

    <a-table
        :columns="columns"
        :data-source="records"
        :loading="loading"
        :pagination="false"
        row-key="id"
        size="middle"
        bordered
        :scroll="{ x: 1850 }"
    >
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pageNum - 1) * pageSize + index + 1 }}
        </template>

        <template v-else-if="column.key === 'sourceType'">
          {{ RETURN_SOURCE_TYPE[record.sourceType] || record.sourceType || '-' }}
        </template>

        <template v-else-if="column.key === 'bizDate'">
          {{ formatDate(record.bizDate) }}
        </template>

        <template v-else-if="column.key === 'totalQty'">
          {{ formatQuantity(record.totalQty) }}
        </template>

        <template v-else-if="column.key === 'totalTaxAmount'">
          {{ formatAmount(record.totalTaxAmount) }}
        </template>

        <template v-else-if="column.key === 'discountAmount'">
          {{ formatAmount(record.discountAmount) }}
        </template>

        <template v-else-if="column.key === 'feeAmount'">
          {{ formatAmount(record.feeAmount) }}
        </template>

        <template v-else-if="column.key === 'finalAmount'">
          {{ formatAmount(record.finalAmount) }}
        </template>

        <template v-else-if="column.key === 'status'">
          <a-tag :color="(RETURN_STATUS[record.status] || {}).color || 'default'">
            {{ (RETURN_STATUS[record.status] || {}).text || '-' }}
          </a-tag>
        </template>

        <template v-else-if="column.key === 'createTime'">
          {{ formatDateTime(record.createTime) }}
        </template>

        <template v-else-if="column.key === 'action'">
          <a-space wrap>
            <a-button type="link" size="small" @click="onPrint(record)">打印</a-button>
            <a-button
                v-if="record.status === '0' && record.sourceType !== 'ECOMMERCE'"
                type="link"
                size="small"
                @click="onEdit(record)"
            >编辑</a-button>
            <a-button v-if="record.status === '0'" type="link" size="small" @click="onAudit(record)">审核</a-button>
            <a-button v-if="record.status === '1'" type="link" size="small" danger @click="onVoid(record)">作废</a-button>
            <a-button v-if="record.status === '0'" type="link" size="small" danger @click="onDelete(record)">删除</a-button>
          </a-space>
        </template>
      </template>
    </a-table>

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

    <SaleReturnModal
        v-model:visible="modalVisible"
        :return-id="editingId"
        @saved="onSaved"
    />
    <SaleReturnPrintModal
        v-model:visible="printVisible"
        :return-id="printId"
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
