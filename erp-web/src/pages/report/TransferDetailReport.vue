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
          <a-input v-model:value="keyword" placeholder="调拨单号 / 商品 / SKU" allow-clear style="width: 230px" />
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
    </div>

    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             row-key="rowKey" size="middle" bordered @change="handleTableChange">
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'bizDate'">{{ formatDateTime(record.bizDate) }}</template>
        <template v-if="column.key === 'qty' || column.key === 'baseQty'">
          {{ formatQuantity(record[column.key]) }}
        </template>
        <template v-if="column.key === 'costPrice' || column.key === 'costAmount'">
          {{ formatAmount(record[column.key]) }}
        </template>
      </template>
    </a-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import { reportTransferDetail } from '@/api/report/stock.js'
import { listDepotOptions } from '@/api/warehouse/bill.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'
import { createPagination } from '@/utils/pagination.js'

const data = ref([])
const loading = ref(false)
const range = ref([dayjs().subtract(29, 'day'), dayjs()])
const depotId = ref(undefined)
const keyword = ref('')
const depotOptions = ref([])
const pagination = createPagination()

const columns = [
  { title: '业务日期', dataIndex: 'bizDate', key: 'bizDate' },
  { title: '调拨单号', dataIndex: 'billNo', key: 'billNo' },
  { title: '调出仓', dataIndex: 'fromDepotName', key: 'fromDepotName' },
  { title: '调入仓', dataIndex: 'toDepotName', key: 'toDepotName' },
  { title: '商品', dataIndex: 'productName', key: 'productName' },
  { title: 'SKU', dataIndex: 'skuCode', key: 'skuCode' },
  { title: '数量', dataIndex: 'qty', key: 'qty' },
  { title: '单位', dataIndex: 'unitName', key: 'unitName' },
  { title: '成本单价', dataIndex: 'costPrice', key: 'costPrice' },
  { title: '成本金额', dataIndex: 'costAmount', key: 'costAmount' },
  { title: '备注', dataIndex: 'remark', key: 'remark' },
]

const formatDateTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'

const buildQuery = () => ({
  startDate: range.value?.[0]?.format('YYYY-MM-DD'),
  endDate: range.value?.[1]?.format('YYYY-MM-DD'),
  depotId: depotId.value,
  keyword: keyword.value,
  pageNum: pagination.value.current,
  pageSize: pagination.value.pageSize,
})

const loadData = () => {
  loading.value = true
  reportTransferDetail(buildQuery()).then(res => {
    const rows = res.data.data.records || []
    rows.forEach((row, index) => {
      row.rowKey = `${row.billId}-${row.skuId}-${index}`
    })
    data.value = rows
    pagination.value.total = res.data.data.total
  }).catch(err => {
    console.log('调拨明细加载失败', err)
  }).finally(() => {
    loading.value = false
  })
}

const handleTableChange = pag => {
  pagination.value.current = pag.current
  pagination.value.pageSize = pag.pageSize
  loadData()
}

const handleSearch = () => {
  pagination.value.current = 1
  loadData()
}

const handleReset = () => {
  range.value = [dayjs().subtract(29, 'day'), dayjs()]
  depotId.value = undefined
  keyword.value = ''
  handleSearch()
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
</style>
