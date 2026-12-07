<template>
  <StockBillList bill-type="PURCHASE_IN" bill-label="入库单" :type-options="typeOptions" />
</template>
<script setup>
import StockBillList from './StockBillList.vue'

// 入库单包含采购入库与其他入库，列表上方可按类型筛选
const typeOptions = [
  { value: 'PURCHASE_IN', label: '采购入库' },
  { value: 'OTHER_IN', label: '其他入库' },
]
</script>
