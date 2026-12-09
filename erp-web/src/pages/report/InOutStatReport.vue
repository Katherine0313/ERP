<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-range-picker v-model:value="range" style="width: 240px" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="depotId" allow-clear placeholder="全部仓库" style="width: 150px"
                    :options="depotOptions" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="groupBy" style="width: 140px"
                    :options="REPORT_GROUP_BY" />
        </a-form-item>
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="商品名称 / SKU 编码" allow-clear style="width: 220px" />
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
          <a-statistic title="入库数量" :value="totals.inQty" :precision="0" />
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="出库数量" :value="totals.outQty" :precision="0" />
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="期末结存数量" :value="totals.closingQty" :precision="0" />
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card size="small">
          <a-statistic title="结存差异" :value="totals.diffQty" :precision="0"
                       :value-style="{ color: totals.diffQty === 0 ? '' : '#cf1322' }" />
        </a-card>
      </a-col>
    </a-row>

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="false"
             row-key="rowKey" size="middle" bordered>
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'openingQty' || column.key === 'inQty' || column.key === 'outQty'
                        || column.key === 'closingQty' || column.key === 'currentQty'">
          {{ formatQuantity(record[column.key]) }}
        </template>
        <template v-else-if="column.key === 'diffQty'">
          <span :style="{ color: Number(record.diffQty || 0) === 0 ? '' : '#cf1322' }">
            {{ formatQuantity(record.diffQty) }}
          </span>
        </template>
        <template v-else-if="column.key === 'openingAmount' || column.key === 'inAmount'
                        || column.key === 'outAmount' || column.key === 'inCostAmount' || column.key === 'outCostAmount'">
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
import { reportInOut } from '@/api/report/stock.js'
import { listDepotOptions } from '@/api/warehouse/bill.js'
import { REPORT_GROUP_BY } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'

const data = ref([])
const loading = ref(false)
const range = ref([dayjs().subtract(29, 'day'), dayjs()])
const depotId = ref(undefined)
const groupBy = ref('SKU')
const keyword = ref('')
const depotOptions = ref([])

const columns = computed(() => {
  const dims = []
  if (groupBy.value === 'DEPOT') {
    dims.push({ title: '仓库', dataIndex: 'depotName', key: 'depotName' })
  } else if (groupBy.value === 'CATEGORY') {
    dims.push({ title: '类目', dataIndex: 'categoryName', key: 'categoryName' })
  } else if (groupBy.value === 'PRODUCT') {
    dims.push({ title: '商品', dataIndex: 'productName', key: 'productName' })
    dims.push({ title: '类目', dataIndex: 'categoryName', key: 'categoryName' })
  } else {
    dims.push({ title: '仓库', dataIndex: 'depotName', key: 'depotName' })
    dims.push({ title: '商品', dataIndex: 'productName', key: 'productName' })
    dims.push({ title: 'SKU', dataIndex: 'skuCode', key: 'skuCode' })
    dims.push({ title: '类目', dataIndex: 'categoryName', key: 'categoryName' })
  }
  return [
    ...dims,
    { title: '期初数量', key: 'openingQty' },
    { title: '入库数量', key: 'inQty' },
    { title: '出库数量', key: 'outQty' },
    { title: '期末数量', key: 'closingQty' },
    { title: '当前结存', key: 'currentQty' },
    { title: '差异', key: 'diffQty' },
    { title: '入库金额', key: 'inAmount' },
    { title: '出库金额', key: 'outAmount' },
    { title: '入库成本', key: 'inCostAmount' },
    { title: '出库成本', key: 'outCostAmount' },
  ]
})

const totals = computed(() => {
  const sum = key => data.value.reduce((acc, row) => acc + Number(row[key] || 0), 0)
  return {
    inQty: sum('inQty'),
    outQty: sum('outQty'),
    closingQty: sum('closingQty'),
    diffQty: sum('diffQty'),
  }
})

const buildQuery = () => ({
  startDate: range.value?.[0]?.format('YYYY-MM-DD'),
  endDate: range.value?.[1]?.format('YYYY-MM-DD'),
  depotId: depotId.value,
  groupBy: groupBy.value,
  keyword: keyword.value,
})

const loadData = () => {
  loading.value = true
  reportInOut(buildQuery()).then(res => {
    const rows = res.data.data || []
    rows.forEach((row, index) => {
      row.rowKey = `${row.depotId || ''}-${row.productId || ''}-${row.skuId || ''}-${index}`
    })
    data.value = rows
  }).catch(err => {
    console.log('进销存统计加载失败', err)
  }).finally(() => {
    loading.value = false
  })
}

const handleReset = () => {
  range.value = [dayjs().subtract(29, 'day'), dayjs()]
  depotId.value = undefined
  groupBy.value = 'SKU'
  keyword.value = ''
  loadData()
}

onMounted(() => {
  listDepotOptions({ enabled: true }).then(res => {
    depotOptions.value = (res.data.data || []).map(item => ({ value: item.id, label: item.depotName }))
  }).catch(err => console.log('仓库下拉加载失败', err))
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
