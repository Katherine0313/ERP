<template>
  <div>
    <a-tabs v-model:activeKey="activeTab">
      <a-tab-pane key="orders" tab="同步记录">
        <!-- 概览 -->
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

        <div class="head">
          <a-form layout="inline">
            <a-form-item>
              <a-select v-model:value="syncStatus" allow-clear placeholder="全部状态" style="width: 140px"
                        :options="STATUS_OPTIONS" />
            </a-form-item>
            <a-form-item>
              <a-input v-model:value="sourceOrderNo" placeholder="订单号模糊查询" allow-clear style="width: 220px" />
            </a-form-item>
            <a-form-item>
              <a-range-picker v-model:value="timeRange" show-time style="width: 360px" />
            </a-form-item>
            <a-form-item>
              <a-button type="primary" @click="handleSyncSearch">
                <SearchOutlined />
                搜索
              </a-button>
            </a-form-item>
            <a-form-item>
              <a-button @click="handleSyncReset">重置</a-button>
            </a-form-item>
          </a-form>
          <div class="toolbar">
            <a-space>
              <a-button @click="loadSync">刷新</a-button>
            </a-space>
          </div>
        </div>

        <!-- 同步记录列表 -->
        <a-table class="title" :dataSource="syncData" :columns="syncColumns" :loading="syncLoading"
                 :pagination="syncPagination" row-key="id" size="middle" bordered @change="handleSyncTableChange">
          <template #bodyCell="{column, record, index}">
            <template v-if="column.key === 'index'">
              {{ (syncPagination.current - 1) * syncPagination.pageSize + index + 1 }}
            </template>
            <template v-if="column.key === 'sourceStatus'">
              {{ SOURCE_STATUS[record.sourceStatus] || record.sourceStatus || '-' }}
            </template>
            <template v-if="column.key === 'syncStatus'">
              <a-tag :color="(SYNC_STATUS[record.syncStatus] || {}).color || 'default'">
                {{ (SYNC_STATUS[record.syncStatus] || {}).text || record.syncStatus }}
              </a-tag>
            </template>
            <template v-if="column.key === 'lastAction'">
              {{ ACTION_TEXT[record.lastAction] || record.lastAction || '-' }}
            </template>
            <template v-if="column.key === 'updateTime'">
              {{ formatDateTime(record.updateTime) }}
            </template>
            <template v-if="column.key === 'action'">
              <a-button type="link" size="small" @click="onView(record)">详情</a-button>
              <a-button v-if="canRetry(record)" type="link" size="small" @click="onRetry(record)">重试</a-button>
              <a-button v-if="canIgnore(record)" type="link" size="small" danger @click="onIgnore(record)">忽略</a-button>
            </template>
          </template>
        </a-table>
      </a-tab-pane>

      <a-tab-pane key="events" tab="事件记录">
        <div class="head">
          <a-form layout="inline">
            <a-form-item>
              <a-select v-model:value="eventProcessStatus" allow-clear placeholder="全部状态" style="width: 140px"
                        :options="EVENT_STATUS_OPTIONS" />
            </a-form-item>
            <a-form-item>
              <a-input v-model:value="eventSourceOrderNo" placeholder="订单号模糊查询" allow-clear style="width: 220px" />
            </a-form-item>
            <a-form-item>
              <a-button type="primary" @click="handleEventSearch">
                <SearchOutlined />
                搜索
              </a-button>
            </a-form-item>
            <a-form-item>
              <a-button @click="handleEventReset">重置</a-button>
            </a-form-item>
            <a-form-item>
              <a-button @click="loadEvent">刷新</a-button>
            </a-form-item>
          </a-form>
        </div>

        <!-- 事件记录列表 -->
        <a-table class="title" :dataSource="eventData" :columns="eventColumns" :loading="eventLoading"
                 :pagination="eventPagination" row-key="id" size="middle" bordered @change="handleEventTableChange">
          <template #bodyCell="{column, record, index}">
            <template v-if="column.key === 'index'">
              {{ (eventPagination.current - 1) * eventPagination.pageSize + index + 1 }}
            </template>
            <template v-if="column.key === 'eventType'">
              {{ EVENT_TYPE[record.eventType] || record.eventType || '-' }}
            </template>
            <template v-if="column.key === 'orderStatus'">
              {{ SOURCE_STATUS[record.orderStatus] || record.orderStatus || '-' }}
            </template>
            <template v-if="column.key === 'processStatus'">
              <a-tag :color="(EVENT_STATUS[record.processStatus] || {}).color || 'default'">
                {{ (EVENT_STATUS[record.processStatus] || {}).text || record.processStatus }}
              </a-tag>
            </template>
            <template v-if="column.key === 'occurredAt'">
              {{ formatDateTime(record.occurredAt) }}
            </template>
            <template v-if="column.key === 'updateTime'">
              {{ formatDateTime(record.updateTime) }}
            </template>
            <template v-if="column.key === 'action'">
              <a-button type="link" size="small" @click="onViewEvent(record)">详情</a-button>
              <a-button v-if="canRetryEvent(record)" type="link" size="small" @click="onRetryEvent(record)">重试</a-button>
            </template>
          </template>
        </a-table>
      </a-tab-pane>

      <a-tab-pane key="reconcile" tab="每日对账">
        <div class="head">
          <a-form layout="inline">
            <a-form-item>
              <a-date-picker v-model:value="reconcileDate" style="width: 160px" />
            </a-form-item>
            <a-form-item>
              <a-button type="primary" :loading="reconciling" @click="onReconcile(false)">执行对账</a-button>
            </a-form-item>
            <a-form-item>
              <a-button @click="loadReconcile">刷新</a-button>
            </a-form-item>
          </a-form>
        </div>

        <!-- 对账记录列表 -->
        <a-table class="title" :dataSource="reconcileData" :columns="reconcileColumns" :loading="reconcileLoading"
                 :pagination="reconcilePagination" row-key="id" size="middle" bordered
                 @change="handleReconcileTableChange">
          <template #bodyCell="{column, record, index}">
            <template v-if="column.key === 'index'">
              {{ (reconcilePagination.current - 1) * reconcilePagination.pageSize + index + 1 }}
            </template>
            <template v-if="column.key === 'status'">
              <a-tag :color="(reconcileStatusMap[record.status] || {}).color || 'default'">
                {{ (reconcileStatusMap[record.status] || {}).text || record.status }}
              </a-tag>
            </template>
            <template v-if="column.key === 'startTime'">
              {{ formatDateTime(record.startTime) }}
            </template>
            <template v-if="column.key === 'endTime'">
              {{ formatDateTime(record.endTime) }}
            </template>
            <template v-if="column.key === 'action'">
              <a-button type="link" size="small" @click="onViewReconcile(record)">明细</a-button>
            </template>
          </template>
        </a-table>
      </a-tab-pane>
    </a-tabs>

    <!-- 同步记录详情 -->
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

    <!-- 事件记录详情 -->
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

    <!-- 对账明细 -->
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
        <a-table class="detail-table" size="small" bordered row-key="orderNo" :data-source="reconcileDetail.details"
                 :pagination="false" :columns="reconcileDetailColumns">
          <template #bodyCell="{column, record}">
            <template v-if="column.key === 'expected'">{{ formatValue(record.expected) }}</template>
            <template v-if="column.key === 'actual'">{{ formatValue(record.actual) }}</template>
          </template>
        </a-table>
      </template>
    </a-modal>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
// 导入消息组件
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
const reconcileStatusMap = {
  SUCCESS: { text: '一致', color: 'green' },
  MISMATCH: { text: '有差异', color: 'orange' },
  FAILED: { text: '失败', color: 'red' },
}

const activeTab = ref('orders')

// ====================== 概览 =====================
const overview = ref(null)
const loadOverview = () => {
  getSyncOverview().then(res => {
    overview.value = res.data.data
  })
}

// 格式化时间戳：ISO → YYYY-MM-DD HH:mm:ss
const formatDateTime = (value) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-')

// ====================== 同步记录 =====================
const syncData = ref([])
const syncLoading = ref(false)
const syncPagination = ref({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  showTotal: (total) => `共 ${total} 条`,
})
const syncStatus = ref(undefined)
const sourceOrderNo = ref('')
const timeRange = ref(undefined)

// 组装查询参数：时间区间拆成开始/结束两个字段
const buildSyncQuery = () => {
  const params = {
    syncStatus: syncStatus.value,
    sourceOrderNo: sourceOrderNo.value,
    pageNum: syncPagination.value.current,
    pageSize: syncPagination.value.pageSize,
  }
  if (timeRange.value && timeRange.value.length === 2) {
    params.startTime = timeRange.value[0].format('YYYY-MM-DD HH:mm:ss')
    params.endTime = timeRange.value[1].format('YYYY-MM-DD HH:mm:ss')
  }
  return params
}
const loadSync = () => {
  syncLoading.value = true
  pageSyncOrder(buildSyncQuery())
      .then(res => {
        syncData.value = res.data.data.records
        syncPagination.value.total = res.data.data.total
      })
      .catch(err => {
        message.error('网络连接超时，请检查网络后再试')
        console.log('同步记录加载失败', err)
      })
      .finally(() => {
        syncLoading.value = false
      })
}
const handleSyncTableChange = (pag) => {
  syncPagination.value.current = pag.current
  syncPagination.value.pageSize = pag.pageSize
  loadSync()
}
const handleSyncSearch = () => {
  syncPagination.value.current = 1
  loadSync()
}
const handleSyncReset = () => {
  syncStatus.value = undefined
  sourceOrderNo.value = ''
  timeRange.value = undefined
  handleSyncSearch()
}

const syncColumns = [
  {
    title: '序号',
    key: 'index',
    width: 60,
    align: 'center'
  },
  {
    title: '电商订单号',
    dataIndex: 'sourceOrderNo',
    key: 'sourceOrderNo',
    width: 210
  },
  {
    title: '电商状态',
    dataIndex: 'sourceStatus',
    key: 'sourceStatus',
    width: 100,
    align: 'center'
  },
  {
    title: '同步状态',
    dataIndex: 'syncStatus',
    key: 'syncStatus',
    width: 110,
    align: 'center'
  },
  {
    title: '最近动作',
    dataIndex: 'lastAction',
    key: 'lastAction',
    width: 110,
    align: 'center'
  },
  {
    title: 'ERP订单ID',
    dataIndex: 'erpOrderId',
    key: 'erpOrderId',
    width: 100,
    align: 'center'
  },
  {
    title: '重试次数',
    dataIndex: 'retryCount',
    key: 'retryCount',
    width: 90,
    align: 'center'
  },
  {
    title: '失败原因',
    dataIndex: 'lastError',
    key: 'lastError',
    ellipsis: true
  },
  {
    title: '更新时间',
    dataIndex: 'updateTime',
    key: 'updateTime',
    width: 165
  },
  {
    title: '操作',
    key: 'action',
    width: 200,
    align: 'center'
  },
]

const detailVisible = ref(false)
const detailRecord = ref(null)
const onView = (record) => {
  getSyncOrder(record.id)
      .then(res => {
        detailRecord.value = res.data.data
        detailVisible.value = true
      })
      .catch(err => {
        console.log('同步记录详情加载失败', err)
      })
}
// 原始报文格式化：JSON 字符串美化展示
const prettyPayload = (value) => {
  if (!value) return ''
  try {
    return JSON.stringify(JSON.parse(value), null, 2)
  } catch (e) {
    return value
  }
}
const canRetry = (record) => record.syncStatus !== 'SUCCESS' && record.syncStatus !== 'IGNORED'
const canIgnore = (record) => ['WAITING_MAPPING', 'RETRY', 'MANUAL'].includes(record.syncStatus)

// 同步记录操作后，列表和概览一起刷新
const reloadSyncAndOverview = () => Promise.all([loadSync(), loadOverview()])
const onRetry = (record) => {
  Modal.confirm({
    title: '重试确认',
    content: `确定重新同步电商订单「${record.sourceOrderNo}」吗？`,
    okText: '确定',
    cancelText: '取消',
    onOk() {
      retrySyncOrder(record.id)
          .then(res => {
            const result = res.data.data
            message.success(`重试完成：${SYNC_STATUS[result.syncStatus]?.text || result.syncStatus}`)
            reloadSyncAndOverview()
          })
          .catch(err => {
            message.error('重试失败')
            console.log('同步记录重试失败', err)
          })
    },
  })
}
const onIgnore = (record) => {
  Modal.confirm({
    title: '忽略确认',
    content: `确定忽略电商订单「${record.sourceOrderNo}」吗？忽略后不再自动重试。`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      ignoreSyncOrder(record.id)
          .then(() => {
            message.success('已忽略')
            reloadSyncAndOverview()
          })
          .catch(err => {
            message.error('忽略失败')
            console.log('同步记录忽略失败', err)
          })
    },
  })
}

// ====================== 事件记录 =====================
const eventData = ref([])
const eventLoading = ref(false)
const eventPagination = ref({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  showTotal: (total) => `共 ${total} 条`,
})
const eventProcessStatus = ref(undefined)
const eventSourceOrderNo = ref('')

const buildEventQuery = () => ({
  processStatus: eventProcessStatus.value,
  sourceOrderNo: eventSourceOrderNo.value,
  pageNum: eventPagination.value.current,
  pageSize: eventPagination.value.pageSize,
})
const loadEvent = () => {
  eventLoading.value = true
  pageEvent(buildEventQuery())
      .then(res => {
        eventData.value = res.data.data.records
        eventPagination.value.total = res.data.data.total
      })
      .catch(err => {
        message.error('网络连接超时，请检查网络后再试')
        console.log('事件记录加载失败', err)
      })
      .finally(() => {
        eventLoading.value = false
      })
}
const handleEventTableChange = (pag) => {
  eventPagination.value.current = pag.current
  eventPagination.value.pageSize = pag.pageSize
  loadEvent()
}
const handleEventSearch = () => {
  eventPagination.value.current = 1
  loadEvent()
}
const handleEventReset = () => {
  eventProcessStatus.value = undefined
  eventSourceOrderNo.value = ''
  handleEventSearch()
}

const eventColumns = [
  {
    title: '序号',
    key: 'index',
    width: 60,
    align: 'center'
  },
  {
    title: '事件类型',
    dataIndex: 'eventType',
    key: 'eventType',
    width: 110,
    align: 'center'
  },
  {
    title: '电商订单号',
    dataIndex: 'sourceOrderNo',
    key: 'sourceOrderNo',
    width: 210
  },
  {
    title: '电商状态',
    dataIndex: 'orderStatus',
    key: 'orderStatus',
    width: 100,
    align: 'center'
  },
  {
    title: '处理状态',
    dataIndex: 'processStatus',
    key: 'processStatus',
    width: 110,
    align: 'center'
  },
  {
    title: '重试次数',
    dataIndex: 'retryCount',
    key: 'retryCount',
    width: 90,
    align: 'center'
  },
  {
    title: '失败原因',
    dataIndex: 'lastError',
    key: 'lastError',
    ellipsis: true
  },
  {
    title: '事件时间',
    dataIndex: 'occurredAt',
    key: 'occurredAt',
    width: 165
  },
  {
    title: '更新时间',
    dataIndex: 'updateTime',
    key: 'updateTime',
    width: 165
  },
  {
    title: '操作',
    key: 'action',
    width: 140,
    align: 'center'
  },
]

const eventDetailVisible = ref(false)
const eventDetail = ref(null)
const onViewEvent = (record) => {
  getEvent(record.id)
      .then(res => {
        eventDetail.value = res.data.data
        eventDetailVisible.value = true
      })
      .catch(err => {
        console.log('事件记录详情加载失败', err)
      })
}
const canRetryEvent = (record) => ['RECEIVED', 'MANUAL', 'FAILED'].includes(record.processStatus)
const onRetryEvent = (record) => {
  Modal.confirm({
    title: '重试确认',
    content: `确定重新处理电商订单「${record.sourceOrderNo}」的事件吗？`,
    okText: '确定',
    cancelText: '取消',
    onOk() {
      retryEvent(record.id)
          .then(res => {
            const result = res.data.data
            message.success(`重试完成：${SYNC_STATUS[result.syncStatus]?.text || result.syncStatus}`)
            reloadEventSyncAndOverview()
          })
          .catch(err => {
            message.error('重试失败')
            console.log('事件重试失败', err)
          })
    },
  })
}
// 事件重试后，事件、同步记录和概览一起刷新
const reloadEventSyncAndOverview = () => Promise.all([loadEvent(), loadSync(), loadOverview()])

// ====================== 每日对账 =====================
const reconcileDate = ref(dayjs().subtract(1, 'day'))
const reconciling = ref(false)
const reconcileData = ref([])
const reconcileLoading = ref(false)
const reconcilePagination = ref({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  showTotal: (total) => `共 ${total} 条`,
})

const loadReconcile = () => {
  reconcileLoading.value = true
  pageReconcileRuns({
    pageNum: reconcilePagination.value.current,
    pageSize: reconcilePagination.value.pageSize,
  })
      .then(res => {
        reconcileData.value = res.data.data.records
        reconcilePagination.value.total = res.data.data.total
      })
      .catch(err => {
        message.error('网络连接超时，请检查网络后再试')
        console.log('对账记录加载失败', err)
      })
      .finally(() => {
        reconcileLoading.value = false
      })
}
const handleReconcileTableChange = (pag) => {
  reconcilePagination.value.current = pag.current
  reconcilePagination.value.pageSize = pag.pageSize
  loadReconcile()
}

const reconcileColumns = [
  {
    title: '序号',
    key: 'index',
    width: 60,
    align: 'center'
  },
  {
    title: '业务日期',
    dataIndex: 'businessDate',
    key: 'businessDate',
    width: 120,
    align: 'center'
  },
  {
    title: '电商订单数',
    dataIndex: 'expectedCount',
    key: 'expectedCount',
    width: 110,
    align: 'center'
  },
  {
    title: 'ERP登记数',
    dataIndex: 'actualCount',
    key: 'actualCount',
    width: 110,
    align: 'center'
  },
  {
    title: '差异数',
    dataIndex: 'mismatchCount',
    key: 'mismatchCount',
    width: 90,
    align: 'center'
  },
  {
    title: '结果',
    dataIndex: 'status',
    key: 'status',
    width: 100,
    align: 'center'
  },
  {
    title: '开始时间',
    dataIndex: 'startTime',
    key: 'startTime',
    width: 165
  },
  {
    title: '结束时间',
    dataIndex: 'endTime',
    key: 'endTime',
    width: 165
  },
  {
    title: '操作',
    key: 'action',
    width: 100,
    align: 'center'
  },
]
// 对账明细表列
const reconcileDetailColumns = [
  {
    title: '订单号',
    dataIndex: 'orderNo',
    key: 'orderNo',
    width: 200
  },
  {
    title: '差异类型',
    dataIndex: 'type',
    key: 'type',
    width: 110
  },
  {
    title: '说明',
    dataIndex: 'message',
    key: 'message'
  },
  {
    title: '期望值',
    dataIndex: 'expected',
    key: 'expected',
    width: 120
  },
  {
    title: '实际值',
    dataIndex: 'actual',
    key: 'actual',
    width: 120
  },
]

// 执行对账：force 时直接跑，否则先确认
const onReconcile = (force) => {
  if (!reconcileDate.value) {
    message.warning('请选择对账日期')
    return
  }
  const dateText = reconcileDate.value.format('YYYY-MM-DD')
  const action = () => {
    reconciling.value = true
    return runReconcile(dateText)
        .then(res => {
          const result = res.data.data
          message.success(`对账完成：差异 ${result.mismatchCount} 条`)
          Promise.all([loadReconcile(), loadOverview()])
        })
        .catch(err => {
          message.error('对账失败')
          console.log('执行对账失败', err)
        })
        .finally(() => {
          reconciling.value = false
        })
  }
  if (force) {
    action()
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

const reconcileDetailVisible = ref(false)
const reconcileDetail = ref(null)
const onViewReconcile = (record) => {
  getReconcileRun(record.id)
      .then(res => {
        const detail = res.data.data
        let details = []
        if (detail.detailJson) {
          try {
            details = JSON.parse(detail.detailJson)
          } catch (e) {
            details = []
          }
        }
        reconcileDetail.value = { ...detail, details }
        reconcileDetailVisible.value = true
      })
      .catch(err => {
        console.log('对账明细加载失败', err)
      })
}
// 对账明细单元格：数字走金额格式化，其余原样显示
const formatValue = (value) => {
  if (value === null || value === undefined || value === '') return '-'
  if (typeof value === 'number') return formatAmount(value)
  return value
}

onMounted(() => {
  loadOverview()
  loadSync()
  loadEvent()
  loadReconcile()
})
</script>
<style scoped>
.overview {
  margin-bottom: 16px;
}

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
