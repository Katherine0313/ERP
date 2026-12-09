<template>
  <a-modal :visible="visible" title="单据详情" width="1000px" :footer="null" @cancel="close">
    <a-descriptions :column="3" bordered size="small">
      <a-descriptions-item label="单号">{{ billNo }}</a-descriptions-item>
      <a-descriptions-item label="业务日期">{{ formatDate(header.bizDate) }}</a-descriptions-item>
      <a-descriptions-item label="状态">
        <a-tag :color="(PURCHASE_BILL_STATUS[header.status] || {}).color || 'default'">
          {{ (PURCHASE_BILL_STATUS[header.status] || {}).text || '-' }}
        </a-tag>
      </a-descriptions-item>
      <a-descriptions-item v-if="billType === 'REQUISITION'" label="需求部门">
        {{ header.deptName || '-' }}
      </a-descriptions-item>
      <a-descriptions-item v-if="billType === 'REQUISITION'" label="申请人">
        {{ header.applyName || '-' }}
      </a-descriptions-item>
      <a-descriptions-item v-if="hasSupplier" label="供应商">{{ header.supplierName || '-' }}</a-descriptions-item>
      <a-descriptions-item v-if="showDepot" label="仓库">{{ header.depotName || '-' }}</a-descriptions-item>
      <a-descriptions-item v-if="header.orderNo" label="来源订单">{{ header.orderNo }}</a-descriptions-item>
      <a-descriptions-item v-if="header.inNo" label="来源入库单">{{ header.inNo }}</a-descriptions-item>
      <a-descriptions-item v-if="header.sourceNo && !header.orderNo && !header.inNo" label="来源单号">
        {{ header.sourceNo }}
      </a-descriptions-item>
      <a-descriptions-item :label="amountLabel">{{ formatAmount(header.totalAmount) }}</a-descriptions-item>
      <a-descriptions-item v-if="showTax" label="税额">{{ formatAmount(header.taxAmount) }}</a-descriptions-item>
      <a-descriptions-item v-if="showTax" label="价税合计">{{ formatAmount(header.totalTaxAmount) }}</a-descriptions-item>
      <a-descriptions-item v-if="showTax" label="应付总额">{{ formatAmount(header.finalAmount) }}</a-descriptions-item>
      <a-descriptions-item label="备注">{{ header.remark || '-' }}</a-descriptions-item>
    </a-descriptions>

    <a-table :dataSource="items" :columns="columns" :pagination="false" row-key="id" size="small"
             bordered style="margin-top: 16px">
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'product'">
          <div>{{ record.productName }}</div>
          <div class="item-sub">{{ record.skuCode }}</div>
        </template>
        <template v-if="column.key === 'price'">{{ formatAmount(record.price) }}</template>
        <template v-if="column.key === 'amount'">{{ formatAmount(record.amount) }}</template>
        <template v-if="column.key === 'taxTotalAmount'">{{ formatAmount(record.taxTotalAmount) }}</template>
        <template v-if="column.key === 'costAmount'">{{ formatAmount(record.costAmount) }}</template>
        <template v-if="column.key === 'receiveQty'">{{ formatQuantity(record.receiveQty) }}</template>
      </template>
    </a-table>
  </a-modal>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { getRequisition } from '@/api/purchase/requisition.js'
import { getPurchaseOrder } from '@/api/purchase/order.js'
import { getPurchaseIn } from '@/api/purchase/purchaseIn.js'
import { getPurchaseReturn } from '@/api/purchase/purchaseReturn.js'
import { PURCHASE_BILL_STATUS } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  billType: { type: String, default: 'ORDER' },
  billId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible'])

const header = ref({})
const items = ref([])

const showTax = computed(() => props.billType !== 'REQUISITION')
const hasSupplier = computed(() => ['ORDER', 'IN', 'RETURN'].includes(props.billType))
const showDepot = computed(() => ['IN', 'RETURN'].includes(props.billType))
const billNo = computed(() => header.value.requisitionNo || header.value.orderNo
    || header.value.inNo || header.value.returnNo || '-')
const amountLabel = computed(() => props.billType === 'REQUISITION' ? '预估金额' : '不含税金额')

const columns = computed(() => {
  const list = [
    { title: '商品', key: 'product' },
    { title: '规格', dataIndex: 'specText', key: 'specText' },
    { title: '单位', dataIndex: 'unitName', key: 'unitName' },
    { title: '数量', key: 'qty' },
    { title: '单价', key: 'price' },
  ]
  if (showTax.value) {
    list.push({ title: '税率(%)', dataIndex: 'taxRate', key: 'taxRate' })
    list.push({ title: '金额', key: 'amount' })
    list.push({ title: '价税合计', key: 'taxTotalAmount' })
    if (props.billType !== 'ORDER') {
      list.push({ title: '成本金额', key: 'costAmount' })
    }
  } else {
    list.push({ title: '参考金额', key: 'amount' })
  }
  if (props.billType === 'ORDER') {
    list.push({ title: '已入库数量', key: 'receiveQty' })
  }
  list.push({ title: '备注', dataIndex: 'remark', key: 'remark' })
  return list
})

const formatDate = value => value ? dayjs(value).format('YYYY-MM-DD') : '-'

const loaders = {
  REQUISITION: getRequisition,
  ORDER: getPurchaseOrder,
  IN: getPurchaseIn,
  RETURN: getPurchaseReturn,
}

const loadDetail = id => {
  const loader = loaders[props.billType]
  if (!loader || !id) return
  loader(id).then(res => {
    const data = res.data.data || {}
    header.value = data
    items.value = (data.items || []).map(item => ({
      ...item,
      price: item.price ?? item.suggestPrice ?? 0,
      taxRate: item.taxRate ?? 0,
      costAmount: item.costAmount ?? 0,
      receiveQty: item.receiveQty ?? 0,
    }))
  }).catch(err => {
    console.log('采购单据详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  header.value = {}
  items.value = []
  loadDetail(props.billId)
})

const close = () => emit('update:visible', false)
</script>

<style scoped>
.item-sub {
  color: #999;
  font-size: 12px;
}
</style>
