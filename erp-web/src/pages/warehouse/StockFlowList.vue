<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-select v-model:value="query.depotId" allow-clear placeholder="全部仓库" style="width: 160px"
                    :options="depotOptions" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="query.direction" allow-clear placeholder="全部方向" style="width: 120px"
                    :options="directionOptions" />
        </a-form-item>
        <a-form-item>
          <a-select v-model:value="query.bizType" allow-clear placeholder="全部类型" style="width: 160px"
                    :options="bizTypeOptions" />
        </a-form-item>
        <a-form-item>
          <a-input v-model:value="query.keyword" placeholder="单号 / SKU / 商品名" allow-clear
                   style="width: 200px" />
        </a-form-item>
        <a-form-item>
          <a-range-picker v-model:value="dateRange" value-format="YYYY-MM-DDTHH:mm:ss"
                          show-time style="width: 340px" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="handleSearch"><SearchOutlined />搜索</a-button>
        </a-form-item>
        <a-form-item>
          <a-button @click="handleReset">重置</a-button>
        </a-form-item>
      </a-form>
    </div>

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             :scroll="{ x: 1700 }" row-key="id" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">
          {{ (pagination.current - 1) * pagination.pageSize + index + 1 }}
        </template>
        <template v-if="column.key === 'bizType'">
          {{ WAREHOUSE_STOCK_BIZ_TYPE[record.bizType] || record.bizType }}
        </template>
        <template v-if="column.key === 'direction'">
          <a-tag :color="record.direction === 'IN' ? 'green' : 'red'">
            {{ record.direction === 'IN' ? '入库' : '出库' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'qty'">{{ formatQuantity(record.qty) }}</template>
        <template v-if="column.key === 'amount'">{{ formatAmount(record.amount) }}</template>
        <template v-if="column.key === 'costPrice'">{{ formatAmount(record.costPrice) }}</template>
        <template v-if="column.key === 'costAmount'">{{ formatAmount(record.costAmount) }}</template>
        <template v-if="column.key === 'stockQtyAfter'">{{ formatQuantity(record.stockQtyAfter) }}</template>
        <template v-if="column.key === 'stockAmountAfter'">{{ formatAmount(record.stockAmountAfter) }}</template>
        <template v-if="column.key === 'bizTime'">{{ formatDateTime(record.bizTime) }}</template>
      </template>
    </a-table>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import { pageWarehouseStockFlow } from '@/api/warehouse/stock.js'
import { listDepotOptions } from '@/api/warehouse/bill.js'
import { WAREHOUSE_STOCK_BIZ_TYPE } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import { createPagination } from '@/utils/pagination.js'

const data = ref([])
const loading = ref(false)
const depotOptions = ref([])
const dateRange = ref(undefined)
const pagination = createPagination()
const query = reactive({ depotId: undefined, direction: undefined, bizType: undefined, keyword: '' })

const directionOptions = [
  { value: 'IN', label: '入库' },
  { value: 'OUT', label: '出库' },
]

const bizTypeOptions = Object.keys(WAREHOUSE_STOCK_BIZ_TYPE).map(value => ({
  value, label: WAREHOUSE_STOCK_BIZ_TYPE[value],
}))

const columns = [
  { title: '序号', key: 'index', width: 60, align: 'center' },
  { title: '业务时间', dataIndex: 'bizTime', key: 'bizTime', width: 165 },
  { title: '类型', dataIndex: 'bizType', key: 'bizType', width: 130 },
  { title: '方向', dataIndex: 'direction', key: 'direction', width: 80, align: 'center' },
  { title: '仓库', dataIndex: 'depotName', key: 'depotName', width: 120 },
  { title: '单号', dataIndex: 'bizNo', key: 'bizNo', width: 160 },
  { title: 'SKU', dataIndex: 'skuCode', key: 'skuCode', width: 140 },
  { title: '商品', dataIndex: 'productName', key: 'productName', width: 180 },
  { title: '数量', dataIndex: 'qty', key: 'qty', width: 110 },
  { title: '业务金额', dataIndex: 'amount', key: 'amount', width: 120 },
  { title: '成本单价', dataIndex: 'costPrice', key: 'costPrice', width: 110 },
  { title: '成本金额', dataIndex: 'costAmount', key: 'costAmount', width: 120 },
  { title: '结存后数量', dataIndex: 'stockQtyAfter', key: 'stockQtyAfter', width: 120 },
  { title: '结存后金额', dataIndex: 'stockAmountAfter', key: 'stockAmountAfter', width: 130 },
  { title: '备注', dataIndex: 'remark', key: 'remark', width: 160 },
]

const formatDateTime = (value) => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'

const loadData = () => {
  loading.value = true
  const params = {
    depotId: query.depotId,
    direction: query.direction,
    bizType: query.bizType,
    keyword: query.keyword,
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
  }
  if (dateRange.value && dateRange.value.length === 2) {
    params.bizDateStart = dateRange.value[0]
    params.bizDateEnd = dateRange.value[1]
  }
  pageWarehouseStockFlow(params).then(res => {
    data.value = res.data.data.records
    pagination.value.total = res.data.data.total
  }).catch(err => {
    console.log('库存流水加载失败', err)
  }).finally(() => {
    loading.value = false
  })
}

const handleSearch = () => { pagination.value.current = 1; loadData() }
const handleReset = () => {
  query.depotId = undefined
  query.direction = undefined
  query.bizType = undefined
  query.keyword = ''
  dateRange.value = undefined
  handleSearch()
}
const handleTableChange = (pag) => {
  pagination.value.current = pag.current
  pagination.value.pageSize = pag.pageSize
  loadData()
}

onMounted(() => {
  listDepotOptions({ enabled: true }).then(res => {
    depotOptions.value = (res.data.data || []).map(item => ({ value: item.id, label: item.depotName }))
  })
  loadData()
})
</script>

<style scoped>
.head { margin: 10px 0; }
</style>
