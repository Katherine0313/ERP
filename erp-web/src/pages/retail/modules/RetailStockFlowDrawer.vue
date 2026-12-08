<template>
  <a-drawer :visible="visible" title="库存流水" width="1000"
            @close="emit('update:visible', false)">
    <div class="toolbar">
      <span class="sku">{{ skuCode }}</span>
      <a-select v-model:value="bizType" allow-clear placeholder="业务类型"
                :options="bizOptions" style="width: 160px; margin-left: 12px" @change="pageNum = 1; load()"/>
    </div>
    <a-table :columns="columns" :data-source="rows" :loading="loading"
             :pagination="{ current: pageNum, pageSize: pageSize, total: total, showSizeChanger: true }"
             row-key="id" size="middle" bordered @change="onTableChange">
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'bizTime'">{{ record.bizTime ? record.bizTime.replace('T', ' ') : '-' }}</template>
        <template v-else-if="column.dataIndex === 'bizType'">{{ bizText(record.bizType) }}</template>
        <template v-else-if="column.dataIndex === 'direction'">
          <a-tag :color="record.direction === 'IN' ? 'green' : 'red'">{{ record.direction === 'IN' ? '入库' : '出库' }}</a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'qty'">{{ fmtQty(record.qty) }}</template>
        <template v-else-if="['price', 'amount', 'stockAmountAfter'].includes(column.dataIndex)">{{ fmtAmt(record[column.dataIndex]) }}</template>
        <template v-else-if="column.dataIndex === 'stockQtyAfter'">{{ fmtQty(record.stockQtyAfter) }}</template>
      </template>
    </a-table>
  </a-drawer>
</template>

<script setup>
import { ref, watch } from 'vue'
import { pageRetailStockFlow } from '@/api/retail/stock.js'
import { RETAIL_STOCK_BIZ_TYPE } from '@/utils/dict.js'

const props = defineProps({
    visible: { type: Boolean, default: false },
    skuId: { type: [Number, String], default: null },
    skuCode: { type: String, default: '' },
})
const emit = defineEmits(['update:visible'])

const loading = ref(false)
const bizType = ref(undefined)
const rows = ref([])
const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)

const bizOptions = Object.entries(RETAIL_STOCK_BIZ_TYPE).map(([value, label]) => ({ value, label }))

const columns = [
    { title: '时间', dataIndex: 'bizTime', width: 170 },
    { title: '业务类型', dataIndex: 'bizType', width: 120 },
    { title: '业务单号', dataIndex: 'bizNo', width: 170 },
    { title: '方向', dataIndex: 'direction', width: 80, align: 'center' },
    { title: '数量', dataIndex: 'qty', width: 110, align: 'right' },
    { title: '单价', dataIndex: 'price', width: 110, align: 'right' },
    { title: '金额', dataIndex: 'amount', width: 110, align: 'right' },
    { title: '结存数量', dataIndex: 'stockQtyAfter', width: 110, align: 'right' },
    { title: '结存金额', dataIndex: 'stockAmountAfter', width: 110, align: 'right' },
]

const load = () => {
    if (!props.skuId) return
    loading.value = true
    pageRetailStockFlow({
        depotId: 0,
        skuId: props.skuId,
        bizType: bizType.value || undefined,
        pageNum: pageNum.value,
        pageSize: pageSize.value,
    })
        .then(res => {
            const data = res.data.data || {}
            rows.value = data.records || []
            total.value = data.total || 0
        })
        .catch(err => {
            console.log('库存流水加载失败', err)
        })
        .finally(() => {
            loading.value = false
        })
}

const onTableChange = (pagination) => {
    pageNum.value = pagination.current
    pageSize.value = pagination.pageSize
    load()
}

const fmtAmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))
const fmtQty = (v) => (v == null ? '0' : Number(v).toFixed(4))
const bizText = (v) => RETAIL_STOCK_BIZ_TYPE[v] || v || '-'

watch(() => props.visible, (v) => {
    if (v) {
        bizType.value = undefined
        pageNum.value = 1
        load()
    }
})
</script>

<style scoped>
.toolbar { margin-bottom: 12px; }
.sku { font-weight: 600; }
</style>
