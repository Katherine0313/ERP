<template>
  <div>
    <div class="head">
      <a-form layout="inline">
        <a-form-item>
          <a-select v-model:value="depotId" allow-clear placeholder="全部仓库" style="width: 160px"
                    :options="depotOptions" />
        </a-form-item>
        <a-form-item>
          <a-input v-model:value="keyword" placeholder="SKU / 商品名" allow-clear style="width: 180px" />
        </a-form-item>
        <a-form-item>
          <a-range-picker v-model:value="dateRange" value-format="YYYY-MM-DDTHH:mm:ss"
                          show-time style="width: 340px" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="loadData"><SearchOutlined />查询</a-button>
        </a-form-item>
      </a-form>
    </div>
    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="false"
             :scroll="{ x: 1000 }" row-key="skuId" size="middle" bordered>
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">{{ index + 1 }}</template>
        <template v-if="column.key === 'inQty'">{{ formatQuantity(record.inQty) }}</template>
        <template v-if="column.key === 'outQty'">{{ formatQuantity(record.outQty) }}</template>
        <template v-if="column.key === 'endQty'">{{ formatQuantity(record.endQty) }}</template>
      </template>
    </a-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import { warehouseInOutReport } from '@/api/warehouse/stock.js'
import { listDepotOptions } from '@/api/warehouse/bill.js'
import { formatQuantity } from '@/utils/number.js'

const data = ref([])
const loading = ref(false)
const depotId = ref(undefined)
const keyword = ref('')
const dateRange = ref(undefined)
const depotOptions = ref([])

const columns = [
  { title: '序号', key: 'index', width: 60 },
  { title: 'SKU', dataIndex: 'skuCode', key: 'skuCode', width: 160 },
  { title: '商品', dataIndex: 'productName', key: 'productName', width: 220 },
  { title: '期间入库量', dataIndex: 'inQty', key: 'inQty', width: 130 },
  { title: '期间出库量', dataIndex: 'outQty', key: 'outQty', width: 130 },
  { title: '期末结存', dataIndex: 'endQty', key: 'endQty', width: 130 },
]

const loadData = () => {
  loading.value = true
  const params = { depotId: depotId.value, keyword: keyword.value }
  if (dateRange.value && dateRange.value.length === 2) {
    params.start = dateRange.value[0]
    params.end = dateRange.value[1]
  }
  warehouseInOutReport(params).then(res => {
    data.value = res.data.data || []
  }).catch(err => {
    console.log('出入库汇总加载失败', err)
  }).finally(() => {
    loading.value = false
  })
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
