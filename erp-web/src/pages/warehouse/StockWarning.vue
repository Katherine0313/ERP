<template>
  <div>
    <div class="head">
      <a-space>
        <a-button type="primary" @click="loadData">刷新</a-button>
        <span class="tip">低于下限或高于上限的库存行；到「库存查询」页面设置上下限。</span>
      </a-space>
    </div>
    <a-table :dataSource="data" :columns="columns" :loading="loading" :pagination="false"
             :scroll="{ x: 1200 }" row-key="skuId" size="middle" bordered>
      <template #bodyCell="{ column, record, index }">
        <template v-if="column.key === 'index'">{{ index + 1 }}</template>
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

const data = ref([])
const loading = ref(false)

const columns = [
  { title: '序号', key: 'index', width: 60, align: 'center' },
  { title: '仓库', dataIndex: 'depotName', key: 'depotName', width: 150 },
  { title: 'SKU', dataIndex: 'skuCode', key: 'skuCode', width: 150 },
  { title: '商品', dataIndex: 'productName', key: 'productName', width: 220 },
  { title: '当前库存', dataIndex: 'qty', key: 'qty', width: 120 },
  { title: '下限', dataIndex: 'lowQty', key: 'lowQty', width: 110 },
  { title: '上限', dataIndex: 'highQty', key: 'highQty', width: 110 },
  { title: '预警', dataIndex: 'level', key: 'level', width: 110, align: 'center' },
]

const loadData = () => {
  loading.value = true
  warehouseWarning().then(res => {
    data.value = res.data.data || []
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
