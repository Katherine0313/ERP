<script setup>
import { computed, onMounted, ref, watch } from 'vue'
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

const fmt = (v) => v == null ? '0.00' : Number(v).toFixed(2)
const fmtQty = (v) => v == null ? '0' : Number(v).toFixed(4)
const fmtDate = (d) => d ? dayjs(d).format('YYYY-MM-DD') : '-'

async function loadFilterOptions() {
    if (salerOptions.value.length) return
    const res = await listSaler()
    salerOptions.value = res.data.data || []
}

function buildPayload() {
    const payload = {
        salerId: query.value.salerId,
        payMethod: query.value.payMethod,
        refundMethod: query.value.refundMethod,
    }
    if (query.value.bizDateRange && query.value.bizDateRange.length === 2) {
        payload.bizDateStart = query.value.bizDateRange[0].startOf('day').format('YYYY-MM-DDTHH:mm:ss')
        payload.bizDateEnd = query.value.bizDateRange[1].endOf('day').format('YYYY-MM-DDTHH:mm:ss')
    }
    return payload
}

async function loadAll() {
    loading.value = true
    try {
        const payload = buildPayload()
        const [s, t, bs, bp] = await Promise.all([
            getRetailReportSummary(payload),
            getRetailReportTrend(payload),
            getRetailReportBySaler(payload),
            getRetailReportByPay(payload),
        ])
        summary.value = s.data.data
        trend.value = t.data.data || []
        bySaler.value = bs.data.data || []
        byPay.value = bp.data.data || { retail: [], refund: [] }
    } finally { loading.value = false }
}

watch(query, loadAll, { deep: false })
onMounted(async () => { await loadFilterOptions(); await loadAll() })

const trendColumns = computed(() => trendTab.value === 'amount' ? [
    { title: '日期', dataIndex: 'date', width: 120, customRender: ({ record }) => fmtDate(record.date) },
    { title: '零售额', dataIndex: 'retailsAmount', align: 'right', customRender: ({ record }) => fmt(record.retailsAmount) },
    { title: '退货额', dataIndex: 'refundsAmount', align: 'right', customRender: ({ record }) => fmt(record.refundsAmount) },
    { title: '净额', dataIndex: 'netAmount', align: 'right', customRender: ({ record }) => fmt(record.netAmount) },
] : [
    { title: '日期', dataIndex: 'date', width: 120, customRender: ({ record }) => fmtDate(record.date) },
    { title: '销售件数', dataIndex: 'retailsQty', align: 'right', customRender: ({ record }) => fmtQty(record.retailsQty) },
    { title: '退货件数', dataIndex: 'refundsQty', align: 'right', customRender: ({ record }) => fmtQty(record.refundsQty) },
    { title: '净件数', dataIndex: 'netQty', align: 'right', customRender: ({ record }) => fmtQty(record.netQty) },
])

const salerColumns = [
    { title: '收银员', dataIndex: 'salerName', width: 120 },
    { title: '零售单数', dataIndex: 'ordersCount', align: 'right', width: 90 },
    { title: '零售额', dataIndex: 'retailsAmount', align: 'right', width: 110, customRender: ({ record }) => fmt(record.retailsAmount) },
    { title: '退货单', dataIndex: 'returnsCount', align: 'right', width: 90 },
    { title: '退货额', dataIndex: 'refundsAmount', align: 'right', width: 110, customRender: ({ record }) => fmt(record.refundsAmount) },
    { title: '净额', dataIndex: 'netAmount', align: 'right', width: 120, customRender: ({ record }) => fmt(record.netAmount) },
    { title: '零售件数', dataIndex: 'retailsQty', align: 'right', width: 100, customRender: ({ record }) => fmtQty(record.retailsQty) },
    { title: '退货件数', dataIndex: 'refundsQty', align: 'right', width: 100, customRender: ({ record }) => fmtQty(record.refundsQty) },
    { title: '净件数', dataIndex: 'netQty', align: 'right', width: 100, customRender: ({ record }) => fmtQty(record.netQty) },
]

const payColumns = computed(() => [{
    title: byPayTab.value === 'retail' ? '收款方式' : '退款方式',
    dataIndex: 'method', width: 120,
    customRender: ({ record }) => byPayTab.value === 'retail'
        ? (RETAIL_PAY_METHOD[record.method] || record.method || '-')
        : (RETAIL_REFUND_METHOD[record.method] || record.method || '-'),
}, {
    title: '单数', dataIndex: 'count', align: 'right', width: 90,
}, {
    title: byPayTab.value === 'retail' ? '收款金额' : '退款金额',
    dataIndex: 'amount', align: 'right', width: 120, customRender: ({ record }) => fmt(record.amount),
}, {
    title: '件数', dataIndex: 'qty', align: 'right', width: 100,
    customRender: ({ record }) => fmtQty(record.qty),
}])
</script>

<template>
  <div class="page-wrap">
    <!-- 查询 -->
    <a-card :bordered="false" class="filter-card">
      <a-form :model="query" layout="inline" class="filter-form">
        <a-form-item label="日期范围">
          <a-range-picker v-model:value="query.bizDateRange" value-format="YYYY-MM-DD"/>
        </a-form-item>
        <a-form-item label="收银员">
          <a-select v-model:value="query.salerId" allow-clear placeholder="全部"
                    :options="salerOptions.map(s => ({ value: s.id, label: s.name }))"
                    style="width: 150px"/>
        </a-form-item>
        <a-form-item label="收款方式">
          <a-select v-model:value="query.payMethod" allow-clear placeholder="全部" style="width:120px">
            <a-select-option v-for="(v, k) in RETAIL_PAY_METHOD" :key="k" :value="k">{{ v }}</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="退款方式">
          <a-select v-model:value="query.refundMethod" allow-clear placeholder="全部" style="width:120px">
            <a-select-option v-for="(v, k) in RETAIL_REFUND_METHOD" :key="k" :value="k">{{ v }}</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="loadAll">查询</a-button>
          <a-button style="margin-left:8px" @click="() => { query.bizDateRange = [dayjs().startOf('month'), dayjs().endOf('month')]; query.salerId = undefined; query.payMethod = undefined; query.refundMethod = undefined; }">重置本月</a-button>
        </a-form-item>
      </a-form>
    </a-card>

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
      <a-table :columns="trendColumns" :data-source="trend" :pagination="false" bordered size="small" row-key="date"/>
    </a-card>

    <!-- 按收银员 -->
    <a-card :bordered="false" title="按收银员" v-if="bySaler.length">
      <a-table :columns="salerColumns" :data-source="bySaler" :pagination="false" bordered size="small" row-key="salerId"/>
    </a-card>

    <!-- 按收款/退款方式 -->
    <a-card :bordered="false" title="按方式" v-if="byPay.retail.length || byPay.refund.length">
      <div class="card-toolbar">
        <a-radio-group v-model:value="byPayTab" size="small">
          <a-radio-button value="retail">收款方式</a-radio-button>
          <a-radio-button value="refund">退款方式</a-radio-button>
        </a-radio-group>
      </div>
      <a-table :columns="payColumns"
               :data-source="byPayTab === 'retail' ? byPay.retail : byPay.refund"
               :pagination="false" bordered size="small" row-key="method"/>
    </a-card>

    <a-empty v-if="!loading && !summary && !trend.length && !bySaler.length" description="当前查询范围内没有数据"/>
  </div>
</template>

<style scoped>
.page-wrap { padding:16px; display:flex; flex-direction:column; gap:12px; }
.filter-form { display:flex; flex-wrap:wrap; }
.summary-row { display:flex; gap:12px; }
.sum-card { flex:1; min-width:240px; }
.sum-label { font-size:14px; color:#888; }
.sum-amount { font-size:24px; font-weight:700; margin-top:6px; }
.sum-sub { font-size:12px; color:#999; margin-top:4px; }
.sum-green .sum-amount { color:#16a34a; }
.sum-red .sum-amount { color:#dc2626; }
.sum-blue .sum-amount { color:#1677ff; }
.card-toolbar { margin-bottom:8px; }
</style>
