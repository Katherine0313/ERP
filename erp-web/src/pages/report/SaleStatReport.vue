<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-range-picker v-model:value="range" style="width: 240px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="categoryId" allow-clear show-search option-filter-prop="label"
                    placeholder="全部类目" style="width: 160px" :options="categoryOptions" />
        </a-form-item>
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="订单号 / 商品 / SKU" allow-clear style="width: 240px" />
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
          <a-statistic title="销售金额" :value="totals.saleAmount" :precision="2" />
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="退货金额" :value="totals.returnAmount" :precision="2" />
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="净销售额" :value="totals.netAmount" :precision="2" />
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="商品行数" :value="data.length" :precision="0" />
        </a-card>
      </a-col>
    </a-row>

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="false"
             row-key="rowKey" size="middle" bordered>
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'saleQty' || column.key === 'returnQty' || column.key === 'netQty'">
          {{ formatQuantity(record[column.key]) }}
        </template>
        <template v-if="column.key === 'saleAmount' || column.key === 'saleTaxTotal'
                        || column.key === 'returnAmount' || column.key === 'returnTaxTotal'
                        || column.key === 'netAmount'">
          {{ formatAmount(record[column.key]) }}
        </template>
      </template>
    </a-table>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import { reportSaleStat } from '@/api/report/sale.js'
import { listCategory } from '@/api/product/category.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'

const data = ref([])
const loading = ref(false)
const range = ref([dayjs().subtract(29, 'day'), dayjs()])
const categoryId = ref(undefined)
const keyword = ref('')
const categoryOptions = ref([])

const columns = [
  { title: '类目', dataIndex: 'categoryName', key: 'categoryName' },
  { title: '商品', dataIndex: 'productName', key: 'productName' },
  { title: 'SKU', dataIndex: 'skuCode', key: 'skuCode' },
  { title: '销售数量', dataIndex: 'saleQty', key: 'saleQty' },
  { title: '销售金额', dataIndex: 'saleAmount', key: 'saleAmount' },
  { title: '价税合计', dataIndex: 'saleTaxTotal', key: 'saleTaxTotal' },
  { title: '退货数量', dataIndex: 'returnQty', key: 'returnQty' },
  { title: '退货金额', dataIndex: 'returnAmount', key: 'returnAmount' },
  { title: '净数量', dataIndex: 'netQty', key: 'netQty' },
  { title: '净金额', dataIndex: 'netAmount', key: 'netAmount' },
  { title: '订单数', dataIndex: 'orderCount', key: 'orderCount' },
]

const totals = computed(() => {
  const sum = key => data.value.reduce((acc, row) => acc + Number(row[key] || 0), 0)
  return { saleAmount: sum('saleAmount'), returnAmount: sum('returnAmount'), netAmount: sum('netAmount') }
})

const buildQuery = () => ({
  startDate: range.value?.[0]?.format('YYYY-MM-DD'),
  endDate: range.value?.[1]?.format('YYYY-MM-DD'),
  categoryId: categoryId.value,
  keyword: keyword.value,
})

const loadData = () => {
  loading.value = true
  reportSaleStat(buildQuery()).then(res => {
    const rows = res.data.data || []
    rows.forEach((row, index) => {
      row.rowKey = `${row.skuId}-${index}`
    })
    data.value = rows
  }).catch(err => {
    console.log('销售统计加载失败', err)
  }).finally(() => {
    loading.value = false
  })
}

const handleReset = () => {
  range.value = [dayjs().subtract(29, 'day'), dayjs()]
  categoryId.value = undefined
  keyword.value = ''
  loadData()
}

onMounted(() => {
  listCategory().then(res => {
    categoryOptions.value = (res.data.data || []).map(item => ({ value: item.id, label: item.name }))
  }).catch(err => console.log('类目下拉加载失败', err))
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
