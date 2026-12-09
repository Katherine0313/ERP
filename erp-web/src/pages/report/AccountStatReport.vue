<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-range-picker v-model:value="range" style="width: 240px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="accountId" allow-clear show-search option-filter-prop="label"
                    placeholder="全部账户" style="width: 200px" :options="accountOptions" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="loadData">
            <SearchOutlined />
            搜索
          </a-button>
        </a-form-item>
        <a-form-item>
          <a-button @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>
    </div>

    <a-row :gutter="16" class="stat-row">
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="本期收入" :value="totals.inAmount" :precision="2" />
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="本期支出" :value="totals.outAmount" :precision="2" />
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="期末余额" :value="totals.closingAmount" :precision="2" />
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="账面差异" :value="totals.diffAmount" :precision="2"
                       :value-style="{ color: totals.diffAmount === 0 ? '' : '#cf1322' }" />
        </a-card>
      </a-col>
    </a-row>

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="false"
             row-key="accountId" size="middle" bordered>
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'accountType'">
          <a-tag :color="colorOf(FINANCE_ACCOUNT_TYPE, record.accountType)">
            {{ labelOf(FINANCE_ACCOUNT_TYPE, record.accountType) }}
          </a-tag>
        </template>
        <template v-if="column.key === 'openingAmount' || column.key === 'inAmount' || column.key === 'outAmount'
                        || column.key === 'closingAmount' || column.key === 'balance'">
          {{ formatAmount(record[column.key]) }}
        </template>
        <template v-if="column.key === 'diffAmount'">
          <span :style="{ color: Number(record.diffAmount || 0) === 0 ? '' : '#cf1322' }">
            {{ formatAmount(record.diffAmount) }}
          </span>
        </template>
      </template>
    </a-table>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import { reportAccountStat } from '@/api/report/finance.js'
import { listFinanceAccount } from '@/api/finance/account.js'
import { FINANCE_ACCOUNT_TYPE, colorOf, labelOf } from '@/utils/dict.js'
import { formatAmount } from '@/utils/number.js'

const data = ref([])
const loading = ref(false)
const range = ref([dayjs().subtract(29, 'day'), dayjs()])
const accountId = ref(undefined)
const accountOptions = ref([])

const columns = [
  { title: '账户', dataIndex: 'accountName', key: 'accountName' },
  { title: '类型', dataIndex: 'accountType', key: 'accountType' },
  { title: '期初余额', dataIndex: 'openingAmount', key: 'openingAmount' },
  { title: '本期收入', dataIndex: 'inAmount', key: 'inAmount' },
  { title: '本期支出', dataIndex: 'outAmount', key: 'outAmount' },
  { title: '期末余额', dataIndex: 'closingAmount', key: 'closingAmount' },
  { title: '账面余额', dataIndex: 'balance', key: 'balance' },
  { title: '差异', dataIndex: 'diffAmount', key: 'diffAmount' },
  { title: '流水笔数', dataIndex: 'flowCount', key: 'flowCount' },
]

const totals = computed(() => {
  const sum = key => data.value.reduce((acc, row) => acc + Number(row[key] || 0), 0)
  return {
    inAmount: sum('inAmount'),
    outAmount: sum('outAmount'),
    closingAmount: sum('closingAmount'),
    diffAmount: sum('diffAmount'),
  }
})

const buildQuery = () => ({
  startDate: range.value?.[0]?.format('YYYY-MM-DD'),
  endDate: range.value?.[1]?.format('YYYY-MM-DD'),
  accountId: accountId.value,
})

const loadData = () => {
  loading.value = true
  reportAccountStat(buildQuery()).then(res => {
    data.value = res.data.data || []
  }).catch(err => {
    console.log('账户统计加载失败', err)
  }).finally(() => {
    loading.value = false
  })
}

const handleReset = () => {
  range.value = [dayjs().subtract(29, 'day'), dayjs()]
  accountId.value = undefined
  loadData()
}

onMounted(() => {
  listFinanceAccount().then(res => {
    accountOptions.value = (res.data.data || []).map(item => ({
      value: item.id,
      label: item.accountName,
    }))
  }).catch(err => console.log('账户下拉加载失败', err))
  loadData()
})
</script>

<style scoped>
.head {
  margin: 10px 0;
}

.stat-row {
  margin-bottom: 12px;
}
</style>
