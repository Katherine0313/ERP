<template>
  <StockBillList bill-type="SALES_OUT" bill-label="销售出库单"
                 :initial-source-id="sourceId" :auto-open="!!sourceId" />
</template>
<script setup>
import { useRoute } from 'vue-router'
import StockBillList from './StockBillList.vue'

const route = useRoute()
const sourceId = route.query.sourceId || null
</script>
