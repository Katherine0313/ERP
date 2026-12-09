<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-select v-model:value="query.accountId" show-search option-filter-prop="label" allow-clear
                    placeholder="全部账户" style="width: 180px" :options="accountOptions" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="query.direction" allow-clear placeholder="全部方向" style="width: 120px"
                    :options="directionOptions" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="query.flowKind" allow-clear placeholder="全部流水类型" style="width: 140px"
                    :options="flowKindOptions" />
        </a-form-item>
        <a-form-item>
          <a-range-picker v-model:value="dateRange" value-format="YYYY-MM-DDTHH:mm:ss"
                          show-time style="width: 340px" />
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
        <a-button @click="loadData">刷新</a-button>
      </div>
    </div>

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'occurredAt'">
          {{ formatDateTime(record.occurredAt) }}
        </template>
        <template v-if="column.key === 'sourceNo'">
          {{ record.billNo || record.sourceNo || '-' }}
        </template>
        <template v-if="column.key === 'direction'">
          <a-tag :color="(FINANCE_DIRECTION[record.direction] || {}).color || 'default'">
            {{ (FINANCE_DIRECTION[record.direction] || {}).text || '-' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'amount'">
          {{ formatAmount(record.amount) }}
        </template>
        <template v-if="column.key === 'balanceBefore'">
          {{ formatAmount(record.balanceBefore) }}
        </template>
        <template v-if="column.key === 'balanceAfter'">
          {{ formatAmount(record.balanceAfter) }}
        </template>
        <template v-if="column.key === 'flowKind'">
          {{ FINANCE_FLOW_KIND[record.flowKind] || '-' }}
        </template>
      </template>
    </a-table>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { SearchOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import { listFinanceAccount } from '@/api/finance/account.js'
import { pageFinanceFlow } from '@/api/finance/flow.js'
import { FINANCE_DIRECTION, FINANCE_FLOW_KIND } from '@/utils/dict.js'
import { formatAmount } from '@/utils/number.js'

const route = useRoute()
const data = ref([])
const loading = ref(false)
const accountOptions = ref([])
const dateRange = ref(undefined)
const routeAccountId = Number(route.query.accountId)
const query = reactive({
  accountId: Number.isFinite(routeAccountId) && routeAccountId > 0 ? routeAccountId : undefined,
  direction: undefined,
  flowKind: undefined,
})
const pagination = ref({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  showTotal: total => `共 ${total} 条`,
})

const directionOptions = Object.keys(FINANCE_DIRECTION).map(value => ({
  value,
  label: FINANCE_DIRECTION[value].text,
}))
const flowKindOptions = Object.keys(FINANCE_FLOW_KIND).map(value => ({
  value,
  label: FINANCE_FLOW_KIND[value],
}))
const columns = [
  { title: '序号', key: 'index' },
  { title: '过账时间', dataIndex: 'occurredAt', key: 'occurredAt' },
  { title: '账户', dataIndex: 'accountName', key: 'accountName' },
  { title: '来源类型', dataIndex: 'sourceType', key: 'sourceType' },
  { title: '来源资金单编号', dataIndex: 'sourceNo', key: 'sourceNo' },
  { title: '收支方向', dataIndex: 'direction', key: 'direction' },
  { title: '流水金额', dataIndex: 'amount', key: 'amount' },
  { title: '本笔前余额', dataIndex: 'balanceBefore', key: 'balanceBefore' },
  { title: '本笔后余额', dataIndex: 'balanceAfter', key: 'balanceAfter' },
  { title: '流水类型', dataIndex: 'flowKind', key: 'flowKind' },
  { title: '摘要', dataIndex: 'remark', key: 'remark' },
]

const formatDateTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'

const loadData = () => {
  loading.value = true
  const params = {
    accountId: query.accountId,
    direction: query.direction,
    flowKind: query.flowKind,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }
  if (dateRange.value && dateRange.value.length === 2) {
    params.occurredStart = dateRange.value[0]
    params.occurredEnd = dateRange.value[1]
  }
  pageFinanceFlow(params).then(res => {
    data.value = res.data.data.records || []
    pagination.value.total = res.data.data.total
  }).catch(err => {
    console.log('账户流水加载失败', err)
  }).finally(() => {
    loading.value = false
  })
}

const handleSearch = () => {
  pagination.value.current = 1
  loadData()
}

const handleReset = () => {
  query.accountId = undefined
  query.direction = undefined
  query.flowKind = undefined
  dateRange.value = undefined
  handleSearch()
}

const handleTableChange = pag => {
  pagination.value.current = pag.current
  pagination.value.pageSize = pag.pageSize
  loadData()
}

onMounted(() => {
  listFinanceAccount().then(res => {
    accountOptions.value = (res.data.data || []).map(item => ({
      value: item.id,
      label: item.accountName,
    }))
  }).catch(err => {
    console.log('账户下拉加载失败', err)
  })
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
</style>
