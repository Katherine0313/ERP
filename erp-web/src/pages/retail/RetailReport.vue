<template>
  <div class="page-wrap">
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-range-picker v-model:value="query.bizDateRange" value-format="YYYY-MM-DD" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="query.salerId" allow-clear placeholder="全部收银员" style="width: 150px"
                    :options="salerOptions.map(s => ({ value: s.id, label: s.name }))" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="query.payMethod" allow-clear placeholder="全部收款方式" style="width: 140px"
                    :options="payMethodOptions" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="query.refundMethod" allow-clear placeholder="全部退款方式" style="width: 140px"
                    :options="refundMethodOptions" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="loadAll">
            <SearchOutlined />
            搜索
          </a-button>
        </a-form-item>
        <a-form-item>
          <a-button @click="handleReset">重置本月</a-button>
        </a-form-item>
      </a-form>
    </div>

    <!-- 汇总卡片 -->
    <div class="summary-row">
      <a-card :bordered="false" class="sum-card sum-green" v-if="summary">
        <div class="sum-label">零售额（实收）</div>
        <div class="sum-amount">¥ {{ fmt(summary.retailsAmount) }}</div>
        <div class="sum-sub">应得应收 ¥ {{ fmt(summary.retailsReceivable) }} · {{ summary.ordersCount || 0 }} 单 / {{ fmtQty(summary.retailsQty) }} 件</div>
      </a-card>
      <a-card :bordered="false" class="sum-card sum-red" v-if="summary">
        <div class="sum-label">退货额（实退）</div>
        <div class="sum-amount">¥ {{ fmt(summary.refundsAmount) }}</div>
        <div class="sum-sub">应退合计 ¥ {{ fmt(summary.refundsExpect) }} · {{ summary.returnsCount || 0 }} 单 / {{ fmtQty(summary.refundsQty) }} 件</div>
      </a-card>
      <a-card :bordered="false" class="sum-card sum-blue" v-if="summary">
        <div class="sum-label">净额</div>
        <div class="sum-amount">¥ {{ fmt(summary.netAmount) }}</div>
        <div class="sum-sub">净件数 {{ fmtQty(summary.netQty) }} · 客单价 ¥ {{ fmt(summary.avgOrderAmount) }}</div>
      </a-card>
    </div>

    <!-- 趋势 -->
    <a-card :bordered="false" title="按日趋势" v-if="trend.length">
      <div class="card-toolbar">
        <a-radio-group v-model:value="trendTab" size="small">
          <a-radio-button value="amount">按金额</a-radio-button>
          <a-radio-button value="qty">按件数</a-radio-button>
        </a-radio-group>
      </div>
      <a-table class="title" :columns="trendColumns" :dataSource="trend" :pagination="false" bordered size="small"
               row-key="date" />
    </a-card>

    <!-- 按收银员 -->
    <a-card :bordered="false" title="按收银员" v-if="bySaler.length">
      <a-table class="title" :columns="salerColumns" :dataSource="bySaler" :pagination="false" bordered size="small"
               row-key="salerId" />
    </a-card>

    <!-- 按收款/退款方式 -->
    <a-card :bordered="false" title="按方式" v-if="byPay.retail.length || byPay.refund.length">
      <div class="card-toolbar">
        <a-radio-group v-model:value="byPayTab" size="small">
          <a-radio-button value="retail">收款方式</a-radio-button>
          <a-radio-button value="refund">退款方式</a-radio-button>
        </a-radio-group>
      </div>
      <a-table class="title" :columns="payColumns" :data-source="byPayTab === 'retail' ? byPay.retail : byPay.refund"
               :pagination="false" bordered size="small" row-key="method" />
    </a-card>

    <a-empty v-if="!loading && !summary && !trend.length && !bySaler.length" description="当前查询范围内没有数据" />
  </div>
</template>
<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import { listSaler } from '@/api/basic/saler.js'
import {
  getRetailReportByPay,
  getRetailReportBySaler,
  getRetailReportSummary,
  getRetailReportTrend,
} from '@/api/retail/report.js'
import { RETAIL_PAY_METHOD, RETAIL_REFUND_METHOD } from '@/utils/dict.js'

const loading = ref(false)
const summary = ref(null)
const trend = ref([])
const bySaler = ref([])
const byPay = ref({ retail: [], refund: [] })
const salerOptions = ref([])

const query = ref({
  bizDateRange: [dayjs().startOf('month'), dayjs().endOf('month')],
  salerId: undefined,
  payMethod: undefined,
  refundMethod: undefined,
})
const trendTab = ref('amount')  // amount / qty
const byPayTab = ref('retail')   // retail / refund

// 下拉选项
const payMethodOptions = Object.keys(RETAIL_PAY_METHOD).map(value => ({ value, label: RETAIL_PAY_METHOD[value] }))
const refundMethodOptions = Object.keys(RETAIL_REFUND_METHOD).map(value => ({
  value,
  label: RETAIL_REFUND_METHOD[value],
}))
const loadFilterOptions = () => {
  if (salerOptions.value.length) return Promise.resolve()
  return listSaler().then(res => {
    salerOptions.value = res.data.data || []
  })
}

// 格式化函数
const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))
const fmtQty = (v) => (v == null ? '0' : Number(v).toFixed(4))
const fmtDate = (d) => (d ? dayjs(d).format('YYYY-MM-DD') : '-')

// 组装查询参数：日期区间补成当天的起止时间
const buildPayload = () => {
  const payload = {
    salerId: query.value.salerId,
    payMethod: query.value.payMethod,
    refundMethod: query.value.refundMethod,
  }
  if (query.value.bizDateRange && query.value.bizDateRange.length === 2) {
    const [start, end] = query.value.bizDateRange
    // 兼容 dayjs 对象和 value-format 产出的字符串
    payload.bizDateStart = start.startOf
        ? start.startOf('day').format('YYYY-MM-DDTHH:mm:ss')
        : `${start}T00:00:00`
    payload.bizDateEnd = end.endOf
        ? end.endOf('day').format('YYYY-MM-DDTHH:mm:ss')
        : `${end}T23:59:59`
  }
  return payload
}

// 加载报表数据：四个接口并发请求
const loadAll = () => {
  loading.value = true
  const payload = buildPayload()
  Promise.all([
    getRetailReportSummary(payload),
    getRetailReportTrend(payload),
    getRetailReportBySaler(payload),
    getRetailReportByPay(payload),
  ])
      .then(([s, t, bs, bp]) => {
        summary.value = s.data.data
        trend.value = t.data.data || []
        bySaler.value = bs.data.data || []
        byPay.value = bp.data.data || { retail: [], refund: [] }
      })
      .catch(err => {
        console.log('报表加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
}

// 重置：回到本月
const handleReset = () => {
  query.value.bizDateRange = [dayjs().startOf('month'), dayjs().endOf('month')]
  query.value.salerId = undefined
  query.value.payMethod = undefined
  query.value.refundMethod = undefined
  loadAll()
}

// 查询条件变化时自动刷新
watch(query, loadAll, { deep: false })
onMounted(() => {
  loadFilterOptions().then(loadAll)
})

// 趋势表列：按金额 / 按件数切换
const trendColumns = computed(() => trendTab.value === 'amount' ? [
  {
    title: '日期',
    dataIndex: 'date',
    width: 120,
    customRender: ({ record }) => fmtDate(record.date)
  },
  {
    title: '零售额',
    dataIndex: 'retailsAmount',
    align: 'right',
    customRender: ({ record }) => fmt(record.retailsAmount)
  },
  {
    title: '退货额',
    dataIndex: 'refundsAmount',
    align: 'right',
    customRender: ({ record }) => fmt(record.refundsAmount)
  },
  {
    title: '净额',
    dataIndex: 'netAmount',
    align: 'right',
    customRender: ({ record }) => fmt(record.netAmount)
  },
] : [
  {
    title: '日期',
    dataIndex: 'date',
    width: 120,
    customRender: ({ record }) => fmtDate(record.date)
  },
  {
    title: '销售件数',
    dataIndex: 'retailsQty',
    align: 'right',
    customRender: ({ record }) => fmtQty(record.retailsQty)
  },
  {
    title: '退货件数',
    dataIndex: 'refundsQty',
    align: 'right',
    customRender: ({ record }) => fmtQty(record.refundsQty)
  },
  {
    title: '净件数',
    dataIndex: 'netQty',
    align: 'right',
    customRender: ({ record }) => fmtQty(record.netQty)
  },
])

const salerColumns = [
  {
    title: '收银员',
    dataIndex: 'salerName',
    width: 120
  },
  {
    title: '零售单数',
    dataIndex: 'ordersCount',
    align: 'right',
    width: 90
  },
  {
    title: '零售额',
    dataIndex: 'retailsAmount',
    align: 'right',
    width: 110,
    customRender: ({ record }) => fmt(record.retailsAmount)
  },
  {
    title: '退货单',
    dataIndex: 'returnsCount',
    align: 'right',
    width: 90
  },
  {
    title: '退货额',
    dataIndex: 'refundsAmount',
    align: 'right',
    width: 110,
    customRender: ({ record }) => fmt(record.refundsAmount)
  },
  {
    title: '净额',
    dataIndex: 'netAmount',
    align: 'right',
    width: 120,
    customRender: ({ record }) => fmt(record.netAmount)
  },
  {
    title: '零售件数',
    dataIndex: 'retailsQty',
    align: 'right',
    width: 100,
    customRender: ({ record }) => fmtQty(record.retailsQty)
  },
  {
    title: '退货件数',
    dataIndex: 'refundsQty',
    align: 'right',
    width: 100,
    customRender: ({ record }) => fmtQty(record.refundsQty)
  },
  {
    title: '净件数',
    dataIndex: 'netQty',
    align: 'right',
    width: 100,
    customRender: ({ record }) => fmtQty(record.netQty)
  },
]

// 按方式表列：收款 / 退款切换
const payColumns = computed(() => [{
  title: byPayTab.value === 'retail' ? '收款方式' : '退款方式',
  dataIndex: 'method',
  width: 120,
  customRender: ({ record }) => byPayTab.value === 'retail'
      ? (RETAIL_PAY_METHOD[record.method] || record.method || '-')
      : (RETAIL_REFUND_METHOD[record.method] || record.method || '-'),
}, {
  title: '单数',
  dataIndex: 'count',
  align: 'right',
  width: 90,
}, {
  title: byPayTab.value === 'retail' ? '收款金额' : '退款金额',
  dataIndex: 'amount',
  align: 'right',
  width: 120,
  customRender: ({ record }) => fmt(record.amount),
}, {
  title: '件数',
  dataIndex: 'qty',
  align: 'right',
  width: 100,
  customRender: ({ record }) => fmtQty(record.qty),
}])
</script>
<style scoped>
.page-wrap {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.head {
  margin: 10px 0;
}

.filter-form {
  display: flex;
  flex-wrap: wrap;
}

.summary-row {
  display: flex;
  gap: 12px;
}

.sum-card {
  flex: 1;
  min-width: 240px;
}

.sum-label {
  font-size: 14px;
  color: #888;
}

.sum-amount {
  font-size: 24px;
  font-weight: 700;
  margin-top: 6px;
}

.sum-sub {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.sum-green .sum-amount {
  color: #16a34a;
}

.sum-red .sum-amount {
  color: #dc2626;
}

.sum-blue .sum-amount {
  color: #1677ff;
}

.card-toolbar {
  margin-bottom: 8px;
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
</style>
