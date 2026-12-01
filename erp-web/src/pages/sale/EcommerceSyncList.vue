<script setup>
import { onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import { message, Modal } from 'ant-design-vue'
import {
    getEvent,
    getReconcileRun,
    getSyncOrder,
    getSyncOverview,
    ignoreSyncOrder,
    pageEvent,
    pageReconcileRuns,
    pageSyncOrder,
    retryEvent,
    retrySyncOrder,
    runReconcile,
} from '@/api/sale/ecommerce.js'
import { useListPage } from '@/composables/useListPage.js'
import { formatAmount } from '@/utils/number.js'

const SYNC_STATUS = {
    PENDING: { text: '待处理', color: 'default' },
    SUCCESS: { text: '成功', color: 'green' },
    IGNORED: { text: '已忽略', color: 'default' },
    WAITING_MAPPING: { text: '待映射', color: 'orange' },
    RETRY: { text: '待重试', color: 'blue' },
    MANUAL: { text: '人工处理', color: 'red' },
}
const STATUS_OPTIONS = Object.keys(SYNC_STATUS).map(value => ({ value, label: SYNC_STATUS[value].text }))

const SOURCE_STATUS = {
    1: '待付款',
    2: '待确认(已退役)',
    3: '待发货',
    4: '已发货',
    5: '已完成',
    6: '已取消',
    7: '已退款',
}

const ACTION_TEXT = {
    CREATED: '新建ERP订单',
    UPDATED: '更新ERP订单',
    VOIDED: '自动作废',
    VOID_SKIPPED: '已作废跳过',
    INITIALIZED: '初始化哈希',
    IGNORED: '已忽略',
    MANUAL: '转人工',
}

const EVENT_STATUS = {
    RECEIVED: { text: '已接收', color: 'blue' },
    PROCESSED: { text: '已处理', color: 'green' },
    IGNORED: { text: '已忽略', color: 'default' },
    MANUAL: { text: '人工处理', color: 'red' },
    FAILED: { text: '失败', color: 'red' },
}
const EVENT_STATUS_OPTIONS = Object.keys(EVENT_STATUS).map(value => ({ value, label: EVENT_STATUS[value].text }))
const EVENT_TYPE = {
    ORDER_PAID: '订单支付',
    ORDER_CANCELLED: '订单取消',
    ORDER_REFUNDED: '订单退款',
}

const activeTab = ref('orders')

// ---------------- 概览 ----------------
const overview = ref(null)

async function loadOverview() {
    const res = await getSyncOverview()
    overview.value = res.data.data
}

// ---------------- 同步记录 ----------------
function fetchSyncPage(params) {
    const { timeRange, ...rest } = params
    const payload = { ...rest }
    if (timeRange && timeRange.length === 2) {
        payload.startTime = timeRange[0].format('YYYY-MM-DD HH:mm:ss')
        payload.endTime = timeRange[1].format('YYYY-MM-DD HH:mm:ss')
    }
    return pageSyncOrder(payload)
}

const syncQueryDefaults = { syncStatus: undefined, sourceOrderNo: '', timeRange: undefined }
const {
    records: syncRecords,
    total: syncTotal,
    loading: syncLoading,
    pageNum: syncPageNum,
    pageSize: syncPageSize,
    query: syncQuery,
    load: loadSync,
    handleSearch: handleSyncSearch,
    handleReset: handleSyncReset,
    handlePageChange: handleSyncPageChange,
} = useListPage(fetchSyncPage, syncQueryDefaults)

const syncColumns = [
    { title: '序号', key: 'index', width: 60, align: 'center' },
    { title: '电商订单号', dataIndex: 'sourceOrderNo', key: 'sourceOrderNo', width: 210 },
    { title: '电商状态', dataIndex: 'sourceStatus', key: 'sourceStatus', width: 100, align: 'center' },
    { title: '同步状态', dataIndex: 'syncStatus', key: 'syncStatus', width: 110, align: 'center' },
    { title: '最近动作', dataIndex: 'lastAction', key: 'lastAction', width: 110, align: 'center' },
    { title: 'ERP订单ID', dataIndex: 'erpOrderId', key: 'erpOrderId', width: 100, align: 'center' },
    { title: '重试次数', dataIndex: 'retryCount', key: 'retryCount', width: 90, align: 'center' },
    { title: '失败原因', dataIndex: 'lastError', key: 'lastError', ellipsis: true },
    { title: '更新时间', dataIndex: 'updateTime', key: 'updateTime', width: 165 },
    { title: '操作', key: 'action', width: 200, align: 'center' },
]

function formatDateTime(value) {
    return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

const detailVisible = ref(false)
const detailRecord = ref(null)

async function onView(record) {
    const res = await getSyncOrder(record.id)
    detailRecord.value = res.data.data
    detailVisible.value = true
}

function prettyPayload(value) {
    if (!value) {
        return ''
    }
    try {
        return JSON.stringify(JSON.parse(value), null, 2)
    } catch (e) {
        return value
    }
}

function canRetry(record) {
    return record.syncStatus !== 'SUCCESS' && record.syncStatus !== 'IGNORED'
}

function canIgnore(record) {
    return ['WAITING_MAPPING', 'RETRY', 'MANUAL'].includes(record.syncStatus)
}

function onRetry(record) {
    Modal.confirm({
        title: '重试确认',
        content: `确定重新同步电商订单「${record.sourceOrderNo}」吗？`,
        okText: '确定',
        cancelText: '取消',
        async onOk() {
            const res = await retrySyncOrder(record.id)
            const result = res.data.data
            message.success(`重试完成：${SYNC_STATUS[result.syncStatus]?.text || result.syncStatus}`)
            await Promise.all([loadSync(), loadOverview()])
        },
    })
}

function onIgnore(record) {
    Modal.confirm({
        title: '忽略确认',
        content: `确定忽略电商订单「${record.sourceOrderNo}」吗？忽略后不再自动重试。`,
        okText: '确定',
        cancelText: '取消',
        okType: 'danger',
        async onOk() {
            await ignoreSyncOrder(record.id)
            message.success('已忽略')
            await Promise.all([loadSync(), loadOverview()])
        },
    })
}

// ---------------- 事件记录 ----------------
function fetchEventPage(params) {
    return pageEvent(params)
}

const eventQueryDefaults = { processStatus: undefined, sourceOrderNo: '' }
const {
    records: eventRecords,
    total: eventTotal,
    loading: eventLoading,
    pageNum: eventPageNum,
    pageSize: eventPageSize,
    query: eventQuery,
    load: loadEvent,
    handleSearch: handleEventSearch,
    handleReset: handleEventReset,
    handlePageChange: handleEventPageChange,
} = useListPage(fetchEventPage, eventQueryDefaults)

const eventColumns = [
    { title: '序号', key: 'index', width: 60, align: 'center' },
    { title: '事件类型', dataIndex: 'eventType', key: 'eventType', width: 110, align: 'center' },
    { title: '电商订单号', dataIndex: 'sourceOrderNo', key: 'sourceOrderNo', width: 210 },
    { title: '电商状态', dataIndex: 'orderStatus', key: 'orderStatus', width: 100, align: 'center' },
    { title: '处理状态', dataIndex: 'processStatus', key: 'processStatus', width: 110, align: 'center' },
    { title: '重试次数', dataIndex: 'retryCount', key: 'retryCount', width: 90, align: 'center' },
    { title: '失败原因', dataIndex: 'lastError', key: 'lastError', ellipsis: true },
    { title: '事件时间', dataIndex: 'occurredAt', key: 'occurredAt', width: 165 },
    { title: '更新时间', dataIndex: 'updateTime', key: 'updateTime', width: 165 },
    { title: '操作', key: 'action', width: 140, align: 'center' },
]

const eventDetailVisible = ref(false)
const eventDetail = ref(null)

async function onViewEvent(record) {
    const res = await getEvent(record.id)
    eventDetail.value = res.data.data
    eventDetailVisible.value = true
}

function canRetryEvent(record) {
    return ['RECEIVED', 'MANUAL', 'FAILED'].includes(record.processStatus)
}

function onRetryEvent(record) {
    Modal.confirm({
        title: '重试确认',
        content: `确定重新处理电商订单「${record.sourceOrderNo}」的事件吗？`,
        okText: '确定',
        cancelText: '取消',
        async onOk() {
            const res = await retryEvent(record.id)
            const result = res.data.data
            message.success(`重试完成：${SYNC_STATUS[result.syncStatus]?.text || result.syncStatus}`)
            await Promise.all([loadEvent(), loadSync(), loadOverview()])
        },
    })
}

// ---------------- 每日对账 ----------------
const reconcileDate = ref(dayjs().subtract(1, 'day'))
const reconciling = ref(false)

async function fetchReconcilePage(params) {
    return pageReconcileRuns(params)
}

const {
    records: reconcileRecords,
    total: reconcileTotal,
    loading: reconcileLoading,
    pageNum: reconcilePageNum,
    pageSize: reconcilePageSize,
    load: loadReconcile,
    handlePageChange: handleReconcilePageChange,
} = useListPage(fetchReconcilePage, {})

const reconcileColumns = [
    { title: '序号', key: 'index', width: 60, align: 'center' },
    { title: '业务日期', dataIndex: 'businessDate', key: 'businessDate', width: 120, align: 'center' },
    { title: '电商订单数', dataIndex: 'expectedCount', key: 'expectedCount', width: 110, align: 'center' },
    { title: 'ERP登记数', dataIndex: 'actualCount', key: 'actualCount', width: 110, align: 'center' },
    { title: '差异数', dataIndex: 'mismatchCount', key: 'mismatchCount', width: 90, align: 'center' },
    { title: '结果', dataIndex: 'status', key: 'status', width: 100, align: 'center' },
    { title: '开始时间', dataIndex: 'startTime', key: 'startTime', width: 165 },
    { title: '结束时间', dataIndex: 'endTime', key: 'endTime', width: 165 },
    { title: '操作', key: 'action', width: 100, align: 'center' },
]

const reconcileStatusMap = {
    SUCCESS: { text: '一致', color: 'green' },
    MISMATCH: { text: '有差异', color: 'orange' },
    FAILED: { text: '失败', color: 'red' },
}

const reconcileDetailVisible = ref(false)
const reconcileDetail = ref(null)

async function onReconcile(force) {
    if (!reconcileDate.value) {
        message.warning('请选择对账日期')
        return
    }
    const dateText = reconcileDate.value.format('YYYY-MM-DD')
    const action = async () => {
        reconciling.value = true
        try {
            const res = await runReconcile(dateText)
            const result = res.data.data
            message.success(`对账完成：差异 ${result.mismatchCount} 条`)
            await Promise.all([loadReconcile(), loadOverview()])
        } finally {
            reconciling.value = false
        }
    }
    if (force) {
        await action()
        return
    }
    Modal.confirm({
        title: '执行对账',
        content: `确定对 ${dateText} 的电商订单执行对账吗？重复执行会覆盖当天结果。`,
        okText: '执行',
        cancelText: '取消',
        onOk: action,
    })
}

async function onViewReconcile(record) {
    const res = await getReconcileRun(record.id)
    const data = res.data.data
    let details = []
    if (data.detailJson) {
        try {
            details = JSON.parse(data.detailJson)
        } catch (e) {
            details = []
        }
    }
    reconcileDetail.value = { ...data, details }
    reconcileDetailVisible.value = true
}

function formatValue(value) {
    if (value === null || value === undefined || value === '') {
        return '-'
    }
    if (typeof value === 'number') {
        return formatAmount(value)
    }
    return value
}

onMounted(() => {
    loadOverview()
    loadSync()
    loadEvent()
    loadReconcile()
})
</script>

<template>
  <a-card :bordered="false">
    <a-tabs v-model:activeKey="activeTab">
      <a-tab-pane key="orders" tab="同步记录">
        <a-descriptions :column="4" size="small" bordered class="overview">
          <a-descriptions-item label="同步记录总数">{{ overview?.total ?? '-' }}</a-descriptions-item>
          <a-descriptions-item label="成功">{{ overview?.statusCounts?.SUCCESS ?? 0 }}</a-descriptions-item>
          <a-descriptions-item label="待映射">{{ overview?.statusCounts?.WAITING_MAPPING ?? 0 }}</a-descriptions-item>
          <a-descriptions-item label="人工处理">{{ overview?.statusCounts?.MANUAL ?? 0 }}</a-descriptions-item>
          <a-descriptions-item label="待重试">{{ overview?.statusCounts?.RETRY ?? 0 }}</a-descriptions-item>
          <a-descriptions-item label="已忽略">{{ overview?.statusCounts?.IGNORED ?? 0 }}</a-descriptions-item>
          <a-descriptions-item label="最近游标时间" :span="2">
            {{ formatDateTime(overview?.lastCursorUpdatedAt) }}
          </a-descriptions-item>
          <a-descriptions-item label="最近对账日期">{{ overview?.lastReconcileDate || '-' }}</a-descriptions-item>
          <a-descriptions-item label="最近对账结果">{{ overview?.lastReconcileStatus || '-' }}</a-descriptions-item>
          <a-descriptions-item label="最近对账差异">{{ overview?.lastReconcileMismatchCount ?? '-' }}</a-descriptions-item>
        </a-descriptions>

        <a-form :model="syncQuery" layout="inline" class="query" @finish="handleSyncSearch">
          <a-form-item label="同步状态">
            <a-select
                v-model:value="syncQuery.syncStatus"
                allow-clear
                placeholder="全部状态"
                style="width: 140px"
                :options="STATUS_OPTIONS"
            />
          </a-form-item>
          <a-form-item label="电商订单号">
            <a-input v-model:value="syncQuery.sourceOrderNo" placeholder="订单号模糊查询" allow-clear style="width: 220px" />
          </a-form-item>
          <a-form-item label="更新时间">
            <a-range-picker v-model:value="syncQuery.timeRange" show-time style="width: 360px" />
          </a-form-item>
          <a-form-item>
            <a-space>
              <a-button type="primary" html-type="submit">查询</a-button>
              <a-button @click="handleSyncReset">重置</a-button>
            </a-space>
          </a-form-item>
        </a-form>

        <div class="toolbar">
          <a-space>
            <a-button @click="loadSync">刷新</a-button>
          </a-space>
        </div>

        <a-table
            :columns="syncColumns"
            :data-source="syncRecords"
            :loading="syncLoading"
            :pagination="false"
            row-key="id"
            size="middle"
            bordered
        >
          <template #bodyCell="{ column, record, index }">
            <template v-if="column.key === 'index'">
              {{ (syncPageNum - 1) * syncPageSize + index + 1 }}
            </template>
            <template v-else-if="column.key === 'sourceStatus'">
              {{ SOURCE_STATUS[record.sourceStatus] || record.sourceStatus || '-' }}
            </template>
            <template v-else-if="column.key === 'syncStatus'">
              <a-tag :color="(SYNC_STATUS[record.syncStatus] || {}).color || 'default'">
                {{ (SYNC_STATUS[record.syncStatus] || {}).text || record.syncStatus }}
              </a-tag>
            </template>
            <template v-else-if="column.key === 'lastAction'">
              {{ ACTION_TEXT[record.lastAction] || record.lastAction || '-' }}
            </template>
            <template v-else-if="column.key === 'updateTime'">
              {{ formatDateTime(record.updateTime) }}
            </template>
            <template v-else-if="column.key === 'action'">
              <a-space>
                <a-button type="link" size="small" @click="onView(record)">详情</a-button>
                <a-button v-if="canRetry(record)" type="link" size="small" @click="onRetry(record)">重试</a-button>
                <a-button v-if="canIgnore(record)" type="link" size="small" danger @click="onIgnore(record)">忽略</a-button>
              </a-space>
            </template>
          </template>
        </a-table>

        <div class="pager">
          <a-pagination
              :current="syncPageNum"
              :page-size="syncPageSize"
              :total="syncTotal"
              :page-size-options="['10', '20', '50', '100']"
              show-size-changer
              show-quick-jumper
              :show-total="(t) => `共 ${t} 条`"
              @change="handleSyncPageChange"
          />
        </div>
      </a-tab-pane>

      <a-tab-pane key="events" tab="事件记录">
        <a-form :model="eventQuery" layout="inline" class="query" @finish="handleEventSearch">
          <a-form-item label="处理状态">
            <a-select
                v-model:value="eventQuery.processStatus"
                allow-clear
                placeholder="全部状态"
                style="width: 140px"
                :options="EVENT_STATUS_OPTIONS"
            />
          </a-form-item>
          <a-form-item label="电商订单号">
            <a-input v-model:value="eventQuery.sourceOrderNo" placeholder="订单号模糊查询" allow-clear style="width: 220px" />
          </a-form-item>
          <a-form-item>
            <a-space>
              <a-button type="primary" html-type="submit">查询</a-button>
              <a-button @click="handleEventReset">重置</a-button>
              <a-button @click="loadEvent">刷新</a-button>
            </a-space>
          </a-form-item>
        </a-form>

        <a-table
            :columns="eventColumns"
            :data-source="eventRecords"
            :loading="eventLoading"
            :pagination="false"
            row-key="id"
            size="middle"
            bordered
        >
          <template #bodyCell="{ column, record, index }">
            <template v-if="column.key === 'index'">
              {{ (eventPageNum - 1) * eventPageSize + index + 1 }}
            </template>
            <template v-else-if="column.key === 'eventType'">
              {{ EVENT_TYPE[record.eventType] || record.eventType || '-' }}
            </template>
            <template v-else-if="column.key === 'orderStatus'">
              {{ SOURCE_STATUS[record.orderStatus] || record.orderStatus || '-' }}
            </template>
            <template v-else-if="column.key === 'processStatus'">
              <a-tag :color="(EVENT_STATUS[record.processStatus] || {}).color || 'default'">
                {{ (EVENT_STATUS[record.processStatus] || {}).text || record.processStatus }}
              </a-tag>
            </template>
            <template v-else-if="column.key === 'occurredAt'">
              {{ formatDateTime(record.occurredAt) }}
            </template>
            <template v-else-if="column.key === 'updateTime'">
              {{ formatDateTime(record.updateTime) }}
            </template>
            <template v-else-if="column.key === 'action'">
              <a-space>
                <a-button type="link" size="small" @click="onViewEvent(record)">详情</a-button>
                <a-button v-if="canRetryEvent(record)" type="link" size="small" @click="onRetryEvent(record)">重试</a-button>
              </a-space>
            </template>
          </template>
        </a-table>

        <div class="pager">
          <a-pagination
              :current="eventPageNum"
              :page-size="eventPageSize"
              :total="eventTotal"
              :page-size-options="['10', '20', '50', '100']"
              show-size-changer
              show-quick-jumper
              :show-total="(t) => `共 ${t} 条`"
              @change="handleEventPageChange"
          />
        </div>
      </a-tab-pane>

      <a-tab-pane key="reconcile" tab="每日对账">
        <a-form layout="inline" class="query">
          <a-form-item label="对账日期">
            <a-date-picker v-model:value="reconcileDate" style="width: 160px" />
          </a-form-item>
          <a-form-item>
            <a-space>
              <a-button type="primary" :loading="reconciling" @click="onReconcile(false)">执行对账</a-button>
              <a-button @click="loadReconcile">刷新</a-button>
            </a-space>
          </a-form-item>
        </a-form>

        <a-table
            :columns="reconcileColumns"
            :data-source="reconcileRecords"
            :loading="reconcileLoading"
            :pagination="false"
            row-key="id"
            size="middle"
            bordered
        >
          <template #bodyCell="{ column, record, index }">
            <template v-if="column.key === 'index'">
              {{ (reconcilePageNum - 1) * reconcilePageSize + index + 1 }}
            </template>
            <template v-else-if="column.key === 'status'">
              <a-tag :color="(reconcileStatusMap[record.status] || {}).color || 'default'">
                {{ (reconcileStatusMap[record.status] || {}).text || record.status }}
              </a-tag>
            </template>
            <template v-else-if="column.key === 'startTime'">
              {{ formatDateTime(record.startTime) }}
            </template>
            <template v-else-if="column.key === 'endTime'">
              {{ formatDateTime(record.endTime) }}
            </template>
            <template v-else-if="column.key === 'action'">
              <a-button type="link" size="small" @click="onViewReconcile(record)">明细</a-button>
            </template>
          </template>
        </a-table>

        <div class="pager">
          <a-pagination
              :current="reconcilePageNum"
              :page-size="reconcilePageSize"
              :total="reconcileTotal"
              :page-size-options="['10', '20', '50', '100']"
              show-size-changer
              show-quick-jumper
              :show-total="(t) => `共 ${t} 条`"
              @change="handleReconcilePageChange"
          />
        </div>
      </a-tab-pane>
    </a-tabs>

    <a-modal v-model:visible="detailVisible" title="同步记录详情" :footer="null" width="720px">
      <template v-if="detailRecord">
        <a-descriptions :column="2" size="small" bordered>
          <a-descriptions-item label="电商订单号">{{ detailRecord.sourceOrderNo }}</a-descriptions-item>
          <a-descriptions-item label="同步状态">
            {{ (SYNC_STATUS[detailRecord.syncStatus] || {}).text || detailRecord.syncStatus }}
          </a-descriptions-item>
          <a-descriptions-item label="最近动作">{{ ACTION_TEXT[detailRecord.lastAction] || '-' }}</a-descriptions-item>
          <a-descriptions-item label="动作时间">{{ formatDateTime(detailRecord.lastActionTime) }}</a-descriptions-item>
          <a-descriptions-item label="ERP订单ID">{{ detailRecord.erpOrderId || '-' }}</a-descriptions-item>
          <a-descriptions-item label="重试次数">{{ detailRecord.retryCount ?? '-' }}</a-descriptions-item>
          <a-descriptions-item label="失败原因" :span="2">{{ detailRecord.lastError || '-' }}</a-descriptions-item>
        </a-descriptions>
        <div class="payload-title">原始报文</div>
        <pre class="payload">{{ prettyPayload(detailRecord.rawPayload) }}</pre>
      </template>
    </a-modal>

    <a-modal v-model:visible="eventDetailVisible" title="事件记录详情" :footer="null" width="760px">
      <template v-if="eventDetail">
        <a-descriptions :column="2" size="small" bordered>
          <a-descriptions-item label="事件ID" :span="2">{{ eventDetail.eventId }}</a-descriptions-item>
          <a-descriptions-item label="来源系统">{{ eventDetail.sourceSystem || '-' }}</a-descriptions-item>
          <a-descriptions-item label="事件类型">{{ EVENT_TYPE[eventDetail.eventType] || eventDetail.eventType }}</a-descriptions-item>
          <a-descriptions-item label="电商订单号">{{ eventDetail.sourceOrderNo }}</a-descriptions-item>
          <a-descriptions-item label="电商状态">{{ SOURCE_STATUS[eventDetail.orderStatus] || eventDetail.orderStatus || '-' }}</a-descriptions-item>
          <a-descriptions-item label="处理状态">
            {{ (EVENT_STATUS[eventDetail.processStatus] || {}).text || eventDetail.processStatus }}
          </a-descriptions-item>
          <a-descriptions-item label="重试次数">{{ eventDetail.retryCount ?? '-' }}</a-descriptions-item>
          <a-descriptions-item label="事件时间">{{ formatDateTime(eventDetail.occurredAt) }}</a-descriptions-item>
          <a-descriptions-item label="更新时间">{{ formatDateTime(eventDetail.updateTime) }}</a-descriptions-item>
          <a-descriptions-item label="失败原因" :span="2">{{ eventDetail.lastError || '-' }}</a-descriptions-item>
        </a-descriptions>
        <div class="payload-title">原始报文</div>
        <pre class="payload">{{ prettyPayload(eventDetail.rawPayload) }}</pre>
      </template>
    </a-modal>

    <a-modal v-model:visible="reconcileDetailVisible" title="对账明细" :footer="null" width="820px">
      <template v-if="reconcileDetail">
        <a-descriptions :column="3" size="small" bordered>
          <a-descriptions-item label="业务日期">{{ reconcileDetail.businessDate }}</a-descriptions-item>
          <a-descriptions-item label="电商订单数">{{ reconcileDetail.expectedCount }}</a-descriptions-item>
          <a-descriptions-item label="ERP登记数">{{ reconcileDetail.actualCount }}</a-descriptions-item>
          <a-descriptions-item label="差异数">{{ reconcileDetail.mismatchCount }}</a-descriptions-item>
          <a-descriptions-item label="结果">{{ reconcileDetail.status }}</a-descriptions-item>
          <a-descriptions-item label="完成时间">{{ formatDateTime(reconcileDetail.endTime) }}</a-descriptions-item>
        </a-descriptions>
        <a-table
            class="detail-table"
            size="small"
            bordered
            row-key="orderNo"
            :data-source="reconcileDetail.details"
            :pagination="false"
            :columns="[
              { title: '订单号', dataIndex: 'orderNo', key: 'orderNo', width: 200 },
              { title: '差异类型', dataIndex: 'type', key: 'type', width: 110 },
              { title: '说明', dataIndex: 'message', key: 'message' },
              { title: '期望值', dataIndex: 'expected', key: 'expected', width: 120 },
              { title: '实际值', dataIndex: 'actual', key: 'actual', width: 120 },
            ]"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'expected'">{{ formatValue(record.expected) }}</template>
            <template v-else-if="column.key === 'actual'">{{ formatValue(record.actual) }}</template>
          </template>
        </a-table>
      </template>
    </a-modal>
  </a-card>
</template>

<style scoped>
.overview {
  margin-bottom: 16px;
}

.query {
  margin-bottom: 12px;
}

.toolbar {
  margin-bottom: 12px;
}

.pager {
  margin-top: 16px;
  text-align: right;
}

.payload-title {
  margin: 16px 0 8px;
  font-weight: 600;
}

.payload {
  max-height: 360px;
  overflow: auto;
  padding: 12px;
  background: #fafafa;
  border: 1px solid #f0f0f0;
  border-radius: 4px;
  font-size: 12px;
  white-space: pre-wrap;
  word-break: break-all;
}

.detail-table {
  margin-top: 16px;
}
</style>
