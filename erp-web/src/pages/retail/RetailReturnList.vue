<script setup>
import { onMounted, ref } from 'vue'
import dayjs from 'dayjs'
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
import { useListPage } from '@/composables/useListPage.js'
import { RETAIL_RETURN_STATUS, RETAIL_REFUND_METHOD } from '@/utils/dict.js'
import RetailReturnModal from './modules/RetailReturnModal.vue'
import RetailReturnDetailModal from './modules/RetailReturnDetailModal.vue'
import RetailReturnPrintModal from './modules/RetailReturnPrintModal.vue'

function fetchPage(params) {
    const { bizDateRange, ...rest } = params
    const payload = { ...rest }
    if (bizDateRange && bizDateRange.length === 2) {
        payload.bizDateStart = bizDateRange[0].format('YYYY-MM-DD')
        payload.bizDateEnd = bizDateRange[1].format('YYYY-MM-DD')
    }
    return pageRetailReturn(payload)
}

const queryWithDefaults = {
    keyword: '',
    status: undefined,
    refundMethod: undefined,
    salerId: undefined,
    bizDateRange: undefined,
}
const { records, loading, pageNum, pageSize, query, load, handleSearch, handleReset, handlePageChange } =
    useListPage(fetchPage, queryWithDefaults)

const salerOptions = ref([])
async function loadFilterOptions() {
    const res = await listSaler()
    salerOptions.value = res.data.data || []
}

const statusOptions = Object.keys(RETAIL_RETURN_STATUS).map(v => ({
    value: v,
    label: RETAIL_RETURN_STATUS[v].text,
}))
const refundMethodOptions = Object.keys(RETAIL_REFUND_METHOD).map(v => ({
    value: v,
    label: RETAIL_REFUND_METHOD[v],
}))

const columns = [
    { title: '序号', key: 'index', width: 60, align: 'center' },
    { title: '退货单号', dataIndex: 'returnNo', key: 'returnNo', width: 170 },
    { title: '原零售单号', dataIndex: 'sourceOrderNo', key: 'sourceOrderNo', width: 170 },
    { title: '业务时间', dataIndex: 'bizDate', key: 'bizDate', width: 165 },
    { title: '经办人', dataIndex: 'salerName', key: 'salerName', width: 100 },
    { title: '退款方式', dataIndex: 'refundMethod', key: 'refundMethod', width: 100, align: 'center' },
    { title: '件数', dataIndex: 'totalQty', key: 'totalQty', width: 90, align: 'right' },
    { title: '应退', dataIndex: 'totalAmount', key: 'totalAmount', width: 110, align: 'right' },
    { title: '优惠冲减', dataIndex: 'discountAmount', key: 'discountAmount', width: 110, align: 'right' },
    { title: '实退', dataIndex: 'refundAmount', key: 'refundAmount', width: 110, align: 'right' },
    { title: '状态', dataIndex: 'status', key: 'status', width: 90, align: 'center' },
    { title: '退款时间', dataIndex: 'refundTime', key: 'refundTime', width: 165 },
    { title: '操作', key: 'action', width: 260, align: 'center' },
]

function fmtAmt(v) { return v == null ? '-' : Number(v).toFixed(2) }
function fmtNum(v) { return v == null ? '-' : Number(v).toFixed(4) }
function fmtDT(v) { return v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-' }
function tagOf(dict, v) { return dict[v] ? dict[v] : { text: v, color: 'default' } }
function refundLabel(v) { return RETAIL_REFUND_METHOD[v] || v || '-' }

const modalVisible = ref(false)
const editingId = ref(null)
function onCreate() { editingId.value = null; modalVisible.value = true }
function onEdit(r) { editingId.value = r.id; modalVisible.value = true }
function onSaved() { modalVisible.value = false; load() }

const detailVisible = ref(false)
const detailId = ref(null)
function onView(r) { detailId.value = r.id; detailVisible.value = true }
function onDetailEdit(id) { detailVisible.value = false; editingId.value = id; modalVisible.value = true }

const printVisible = ref(false)
const printReturnId = ref(null)
function onPrint(r) { printReturnId.value = r.id; printVisible.value = true }

function onExport() {
    const payload = { ...query.value }
    if (payload.bizDateRange && payload.bizDateRange.length === 2) {
        payload.bizDateStart = payload.bizDateRange[0].format('YYYY-MM-DD')
        payload.bizDateEnd = payload.bizDateRange[1].format('YYYY-MM-DD')
    }
    delete payload.bizDateRange
    message.loading({ content: '导出中...', key: 'retail-return-export' })
    exportRetailReturn(payload).then(res => {
        const blob = new Blob([res.data], { type: 'application/octet-stream' })
        const url = URL.createObjectURL(blob)
        const a = document.createElement('a')
        a.href = url
        a.download = `零售退货_${dayjs().format('YYYYMMDDHHmmss')}.xlsx`
        a.click()
        URL.revokeObjectURL(url)
        message.success({ content: '导出成功', key: 'retail-return-export' })
    }).catch(() => { message.error({ content: '导出失败', key: 'retail-return-export' }) })
}

async function reloadAfterRemove() {
    if (records.value.length === 1 && pageNum.value > 1) pageNum.value -= 1
    await load()
}
function confirm(title, content, action) {
    Modal.confirm({
        title, content, okText: '确定', cancelText: '取消', okType: 'danger',
        async onOk() { await action(); message.success('操作成功'); await load() },
    })
}
function onAudit(r) {
    Modal.confirm({
        title: '审核确认',
        content: `确定审核退货单「${r.returnNo}」吗？审核后将回补库存。`,
        async onOk() { await auditRetailReturn(r.id); message.success('审核成功'); await load() },
    })
}
function onUnaudit(r) {
    Modal.confirm({
        title: '反审核确认',
        content: `确定反审核退货单「${r.returnNo}」吗？将扣回库存。`,
        async onOk() { await unauditRetailReturn(r.id); message.success('反审核成功'); await load() },
    })
}
function onVoid(r) {
    confirm('作废确认', `确定作废退货单「${r.returnNo}」吗？作废后不可恢复。`,
        () => voidRetailReturn(r.id))
}
function onDelete(r) {
    confirm('删除确认', `确定删除退货单「${r.returnNo}」吗？（软删除）`,
        async () => { await deleteRetailReturn(r.id); await reloadAfterRemove() })
}

onMounted(() => { loadFilterOptions() })
</script>

<template>
  <div class="page-wrap">
    <a-card :bordered="false" class="filter-card">
      <a-form :model="query" layout="inline" class="filter-form">
        <a-form-item label="单号">
          <a-input v-model:value="query.keyword" placeholder="退货单号/原单号" allow-clear style="width: 200px"/>
        </a-form-item>
        <a-form-item label="状态">
          <a-select v-model:value="query.status" :options="statusOptions" allow-clear placeholder="全部" style="width: 120px"/>
        </a-form-item>
        <a-form-item label="退款方式">
          <a-select v-model:value="query.refundMethod" :options="refundMethodOptions" allow-clear placeholder="全部" style="width: 120px"/>
        </a-form-item>
        <a-form-item label="经办人">
          <a-select v-model:value="query.salerId" :options="salerOptions.map(s => ({ value: s.id, label: s.name }))"
                    allow-clear placeholder="全部" style="width: 150px"/>
        </a-form-item>
        <a-form-item label="业务时间">
          <a-range-picker v-model:value="query.bizDateRange" value-format="YYYY-MM-DD"/>
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch">查询</a-button>
          <a-button style="margin-left: 8px" @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>
    </a-card>

    <a-card :bordered="false" class="table-card">
      <div class="toolbar">
        <a-button type="primary" @click="onCreate">退款开单</a-button>
        <a-button style="margin-left: 8px" @click="load">刷新</a-button>
        <a-button style="margin-left: 8px" @click="onExport">导出</a-button>
      </div>

      <a-table :columns="columns" :data-source="records" :loading="loading"
               :pagination="{ current: pageNum, pageSize: pageSize, pageSizeOptions: ['10','20','50','100'], showSizeChanger: true, showQuickJumper: true }"
               row-key="id" :row-class-name="(r) => r.status === '2' ? 'void-row' : ''"
               @change="(pg) => handlePageChange(pg.current, pg.pageSize)"
               size="middle" bordered>
        <template #bodyCell="{ column, record, index }">
          <template v-if="column.key === 'index'">
            {{ (pageNum - 1) * pageSize + index + 1 }}
          </template>
          <template v-else-if="column.dataIndex === 'status'">
            <a-tag :color="tagOf(RETAIL_RETURN_STATUS, record.status).color">
              {{ tagOf(RETAIL_RETURN_STATUS, record.status).text }}
            </a-tag>
          </template>
          <template v-else-if="column.dataIndex === 'refundMethod'">
            {{ refundLabel(record.refundMethod) }}
          </template>
          <template v-else-if="['totalAmount','discountAmount','refundAmount'].includes(column.dataIndex)">
            {{ fmtAmt(record[column.dataIndex]) }}
          </template>
          <template v-else-if="column.dataIndex === 'totalQty'">
            {{ fmtNum(record.totalQty) }}
          </template>
          <template v-else-if="['bizDate','refundTime'].includes(column.dataIndex)">
            {{ fmtDT(record[column.dataIndex]) }}
          </template>
          <template v-else-if="column.key === 'action'">
            <a-space>
              <a-button type="link" size="small" @click="onView(record)">详情</a-button>
              <a-button type="link" size="small" @click="onPrint(record)">打印</a-button>
              <a-button v-if="record.status === '0'" type="link" size="small" @click="onEdit(record)">编辑</a-button>
              <a-button v-if="record.status === '0'" type="link" size="small" @click="onAudit(record)">审核</a-button>
              <a-button v-if="record.status === '1'" type="link" size="small" @click="onUnaudit(record)">反审核</a-button>
              <a-button v-if="record.status === '0'" type="link" size="small" danger @click="onVoid(record)">作废</a-button>
              <a-button v-if="record.status === '0'" type="link" size="small" danger @click="onDelete(record)">删除</a-button>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <RetailReturnModal v-model:visible="modalVisible" :return-id="editingId" @saved="onSaved"/>
    <RetailReturnDetailModal v-model:visible="detailVisible" :return-id="detailId"
                             @edit="onDetailEdit" @saved="load"
                             @print="(id) => { printReturnId = id; printVisible = true }"/>
    <RetailReturnPrintModal v-model:visible="printVisible" :return-id="printReturnId"/>
  </div>
</template>

<style scoped>
.page-wrap { padding: 16px; display: flex; flex-direction: column; gap: 12px; }
.filter-form { display: flex; flex-wrap: wrap; }
.toolbar { margin-bottom: 12px; }
</style>
