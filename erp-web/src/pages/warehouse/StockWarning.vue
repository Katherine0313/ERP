<template>
  <div>
    <div class="head">
      <a-space>
        <a-button type="primary" @click="loadData">刷新</a-button>
        <span class="tip">展示全部库存：低于下限为低库存，高于上限为高库存，其余为库存正常。到「库存查询」页面设置上下限。</span>
      </a-space>
    </div>
    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="pagination"
             :scroll="{ x: 1200 }" :row-key="rowKey" size="middle" bordered @change="onTableChange">
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">{{ (pagination.current - 1) * pagination.pageSize + index + 1 }}</template>
        <template v-if="column.key === 'level'">
          <a-tag :color="(STOCK_WARNING_LEVEL[record.level] || {}).color || 'default'">
            {{ (STOCK_WARNING_LEVEL[record.level] || {}).text || record.level }}
          </a-tag>
        </template>
        <template v-if="column.key === 'qty'">{{ formatQuantity(record.qty) }}</template>
        <template v-if="column.key === 'lowQty'">{{ formatQuantity(record.lowQty) }}</template>
        <template v-if="column.key === 'highQty'">{{ formatQuantity(record.highQty) }}</template>
      </template>
    </a-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { warehouseWarning } from '@/api/warehouse/stock.js'
import { STOCK_WARNING_LEVEL } from '@/utils/dict.js'
import { formatQuantity } from '@/utils/number.js'
import { createPagination } from '@/utils/pagination.js'

const data = ref([])
const loading = ref(false)
// 后端一次性返回全量数据，表格做前端分页
const pagination = createPagination()

const columns = [
  { title: '序号', key: 'index', width: 60, align: 'center' },
  { title: '仓库', dataIndex: 'depotName', key: 'depotName', width: 150 },
  { title: 'SKU', dataIndex: 'skuCode', key: 'skuCode', width: 150 },
  { title: '商品', dataIndex: 'productName', key: 'productName', width: 220 },
  { title: '当前库存', dataIndex: 'qty', key: 'qty', width: 120 },
  { title: '下限', dataIndex: 'lowQty', key: 'lowQty', width: 110 },
  { title: '上限', dataIndex: 'highQty', key: 'highQty', width: 110 },
  { title: '库存状态', dataIndex: 'level', key: 'level', width: 110, align: 'center' },
]

const rowKey = (record) => `${record.depotId}-${record.skuId}`

// 翻页 / 切换每页条数（数据已全量返回，无需重新请求）
const onTableChange = (pag) => {
  pagination.value.current = pag.current
  pagination.value.pageSize = pag.pageSize
}

const loadData = () => {
  loading.value = true
  warehouseWarning().then(res => {
    data.value = res.data.data || []
    pagination.value.total = data.value.length
  }).catch(err => {
    console.log('库存预警加载失败', err)
  }).finally(() => {
    loading.value = false
  })
}

onMounted(loadData)
</script>

<style scoped>
.head { margin: 10px 0; }
.tip { color: #999; font-size: 12px; }
</style>
