<template>
  <a-modal
      :visible="visible"
      title="销售订单详情"
      width="1180px"
      :footer="null"
      @cancel="close"
  >
    <a-spin :spinning="loading">
      <template v-if="detail">
        <a-descriptions bordered size="small" :column="3">
          <a-descriptions-item label="订单号">{{ detail.orderNo || '-' }}</a-descriptions-item>
          <a-descriptions-item label="客户">{{ detail.customerName || '-' }}</a-descriptions-item>
          <a-descriptions-item label="销售员">{{ detail.salerName || '-' }}</a-descriptions-item>
          <a-descriptions-item label="业务日期">{{ formatDate(detail.bizDate) }}</a-descriptions-item>
          <a-descriptions-item label="状态">
            <a-tag :color="statusOf(detail.status).color">{{ statusOf(detail.status).text }}</a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="创建时间">{{ formatDateTime(detail.createTime) }}</a-descriptions-item>
          <a-descriptions-item label="备注" :span="2">{{ detail.remark || '-' }}</a-descriptions-item>
        </a-descriptions>

        <!-- 金额汇总 -->
        <div class="summary">
          <div class="summary-item">
            <span class="summary-label">数量合计</span>
            <span class="summary-value">{{ formatQuantity(detail.totalQty) }}</span>
          </div>
          <div class="summary-item">
            <span class="summary-label">不含税金额</span>
            <span class="summary-value">{{ formatAmount(detail.totalAmount) }}</span>
          </div>
          <div class="summary-item">
            <span class="summary-label">税额</span>
            <span class="summary-value">{{ formatAmount(detail.taxAmount) }}</span>
          </div>
          <div class="summary-item">
            <span class="summary-label">价税合计</span>
            <span class="summary-value">{{ formatAmount(detail.totalTaxAmount) }}</span>
          </div>
          <div class="summary-item">
            <span class="summary-label">优惠金额</span>
            <span class="summary-value">{{ formatAmount(detail.discountAmount) }}</span>
          </div>
          <div class="summary-item">
            <span class="summary-label">应收总额</span>
            <span class="summary-value strong">{{ formatAmount(detail.finalAmount) }}</span>
          </div>
        </div>

        <!-- 财务信息：金额均来自后端，不与订金或销售合计混算 -->
        <div class="section-title">财务信息</div>
        <a-descriptions bordered size="small" :column="3">
          <a-descriptions-item label="收款方式">{{ payTypeText(detail.payType) }}</a-descriptions-item>
          <a-descriptions-item label="实收金额">{{ formatAmount(detail.receivedAmount) }}</a-descriptions-item>
          <a-descriptions-item label="订金">{{ formatAmount(detail.depositAmount) }}</a-descriptions-item>
          <a-descriptions-item label="待收金额">{{ formatAmount(detail.debtAmount) }}</a-descriptions-item>
          <a-descriptions-item label="待退金额">{{ formatAmount(detail.refundDueAmount) }}</a-descriptions-item>
        </a-descriptions>

        <div class="section-title">实际支付账户明细</div>
        <a-table
            :columns="paymentColumns"
            :data-source="payments"
            :pagination="false"
            :row-key="(record, index) => index"
            :locale="{ emptyText: '暂无实际支付账户明细' }"
            size="small"
            bordered
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'auditTime'">{{ formatDateTime(record.auditTime) }}</template>
            <template v-else-if="column.key === 'accountType'">{{ accountTypeText(record.accountType) }}</template>
            <template v-else-if="column.key === 'direction'">
              <a-tag :color="directionStatus(record.direction).color">
                {{ directionStatus(record.direction).text }}
              </a-tag>
            </template>
            <template v-else-if="column.key === 'amount'">{{ formatAmount(record.amount) }}</template>
          </template>
        </a-table>

        <!-- 明细 -->
        <a-table
            class="detail-table"
            :columns="columns"
            :data-source="items"
            :pagination="false"
            row-key="id"
            size="small"
            bordered
            :scroll="{ x: 1300 }"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'qty'">{{ formatQuantity(record.qty) }}</template>
            <template v-else-if="column.key === 'price'">{{ formatAmount(record.price) }}</template>
            <template v-else-if="column.key === 'taxRate'">{{ formatTaxRate(record.taxRate) }}</template>
            <template v-else-if="column.key === 'amount'">{{ formatAmount(record.amount) }}</template>
            <template v-else-if="column.key === 'taxAmount'">{{ formatAmount(record.taxAmount) }}</template>
            <template v-else-if="column.key === 'taxTotalAmount'">{{ formatAmount(record.taxTotalAmount) }}</template>
            <template v-else-if="column.key === 'specText'">{{ record.specText || '-' }}</template>
            <template v-else-if="column.key === 'unitName'">{{ record.unitName || '-' }}</template>
            <template v-else-if="column.key === 'remark'">{{ record.remark || '-' }}</template>
          </template>
        </a-table>

        <!-- 费用明细 -->
        <template v-if="fees.length">
          <div class="section-title">费用明细</div>
          <a-table
              :columns="feeColumns"
              :data-source="fees"
              :pagination="false"
              :row-key="(record, index) => index"
              size="small"
              bordered
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'feeType'">{{ FEE_TYPE[record.feeType] || record.feeType }}</template>
              <template v-else-if="column.key === 'amount'">{{ formatAmount(record.amount) }}</template>
              <template v-else-if="column.key === 'source'">{{ record.source || '-' }}</template>
            </template>
          </a-table>
        </template>
        <!-- 退货记录 -->
        <template v-if="returns.length">
          <div class="section-title">退货记录</div>
          <div class="return-summary">
            <span>累计已退数量：{{ formatQuantity(detail.returnedQty) }}</span>
            <span>累计已退金额：{{ formatAmount(detail.returnedAmount) }}</span>
            <span>未退金额：{{ formatAmount(detail.unreturnedAmount) }}</span>
          </div>
          <a-table
              :columns="returnColumns"
              :data-source="returns"
              :pagination="false"
              row-key="id"
              size="small"
              bordered
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'sourceType'">
                {{ RETURN_SOURCE_TYPE[record.sourceType] || record.sourceType || '-' }}
              </template>
              <template v-else-if="column.key === 'bizDate'">{{ formatDate(record.bizDate) }}</template>
              <template v-else-if="column.key === 'totalQty'">{{ formatQuantity(record.totalQty) }}</template>
              <template v-else-if="column.key === 'finalAmount'">{{ formatAmount(record.finalAmount) }}</template>
              <template v-else-if="column.key === 'status'">
                <a-tag :color="(RETURN_STATUS[record.status] || {}).color || 'default'">
                  {{ (RETURN_STATUS[record.status] || {}).text || '-' }}
                </a-tag>
              </template>
            </template>
          </a-table>
        </template>

        <div class="detail-actions">
          <a-button v-if="detail.status === '1' && Number(detail.debtAmount || 0) > 0" type="primary" @click="onCreateReceipt">
            去收款
          </a-button>
          <a-button v-if="detail.status === '1'" type="primary" @click="onCreateOutBound">
            生成出库单
          </a-button>
          <a-button @click="close">关闭</a-button>
        </div>
      </template>
      <a-empty v-else description="暂无数据" />
    </a-spin>
  </a-modal>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { getSaleOrder } from '@/api/sale/order.js'
import { FINANCE_ACCOUNT_TYPE, FINANCE_DIRECTION, ORDER_STATUS, PAY_TYPE, RETURN_SOURCE_TYPE, RETURN_STATUS, labelOf } from '@/utils/dict.js'
import { formatAmount, formatQuantity, formatTaxRate } from '@/utils/number.js'

const props = defineProps({
    visible: { type: Boolean, default: false },
    orderId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible'])

const loading = ref(false)
const detail = ref(null)

// 弹窗打开时加载订单详情
const loadDetail = () => {
    detail.value = null
    if (!props.orderId) return
    loading.value = true
    getSaleOrder(props.orderId)
        .then(res => {
            detail.value = res.data.data
        })
        .catch(err => {
            console.log('销售订单详情加载失败', err)
        })
        .finally(() => {
            loading.value = false
        })
}
watch(() => props.visible, visible => {
    if (!visible) return
    loadDetail()
})

const items = computed(() => detail.value?.items || [])
const fees = computed(() => detail.value?.fees || [])
const returns = computed(() => detail.value?.returns || [])
const payments = computed(() => Array.isArray(detail.value?.payments) ? detail.value.payments : [])

const FEE_TYPE = {
    FREIGHT: '运费',
    INSURANCE: '保险费',
}

const columns = [
    { title: '行号', dataIndex: 'lineNo', key: 'lineNo', width: 60, align: 'center' },
    { title: '商品', dataIndex: 'productName', key: 'productName', width: 200 },
    { title: '规格', dataIndex: 'specText', key: 'specText', width: 150 },
    { title: '单位', dataIndex: 'unitName', key: 'unitName', width: 90 },
    { title: '数量', dataIndex: 'qty', key: 'qty', width: 100 },
    { title: '单价', dataIndex: 'price', key: 'price', width: 110 },
    { title: '税率', dataIndex: 'taxRate', key: 'taxRate', width: 90 },
    { title: '金额', dataIndex: 'amount', key: 'amount', width: 110 },
    { title: '税额', dataIndex: 'taxAmount', key: 'taxAmount', width: 100 },
    { title: '价税合计', dataIndex: 'taxTotalAmount', key: 'taxTotalAmount', width: 110 },
    { title: '备注', dataIndex: 'remark', key: 'remark' },
]

const feeColumns = [
    { title: '费用类型', dataIndex: 'feeType', key: 'feeType', width: 160 },
    { title: '金额', dataIndex: 'amount', key: 'amount', width: 160 },
    { title: '来源', dataIndex: 'source', key: 'source' },
]

const returnColumns = [
    { title: '退货单号', dataIndex: 'returnNo', key: 'returnNo', width: 180 },
    { title: '来源', dataIndex: 'sourceType', key: 'sourceType', width: 90, align: 'center' },
    { title: '业务日期', dataIndex: 'bizDate', key: 'bizDate', width: 110, align: 'center' },
    { title: '退货数量', dataIndex: 'totalQty', key: 'totalQty', width: 100 },
    { title: '应退合计', dataIndex: 'finalAmount', key: 'finalAmount', width: 120 },
    { title: '状态', dataIndex: 'status', key: 'status', width: 90, align: 'center' },
]

const paymentColumns = [
    { title: '资金单号', dataIndex: 'billNo', key: 'billNo' },
    { title: '审核时间', dataIndex: 'auditTime', key: 'auditTime' },
    { title: '账户名称', dataIndex: 'accountName', key: 'accountName' },
    { title: '账户类型', dataIndex: 'accountType', key: 'accountType' },
    { title: '方向', dataIndex: 'direction', key: 'direction' },
    { title: '金额', dataIndex: 'amount', key: 'amount' },
]

const formatDate = (value) => {
    return value ? dayjs(value).format('YYYY-MM-DD') : '-'
}

const formatDateTime = (value) => {
    return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

const statusOf = (value) => {
    return ORDER_STATUS[value] || { text: '-', color: 'default' }
}

const payTypeText = (value) => {
    return PAY_TYPE[value] || value || '-'
}

const accountTypeText = (value) => {
    return value ? labelOf(FINANCE_ACCOUNT_TYPE, value) : '-'
}

const directionStatus = (value) => {
    return FINANCE_DIRECTION[value] || { text: value || '-', color: 'default' }
}

const close = () => {
    emit('update:visible', false)
}

const router = useRouter()
const onCreateOutBound = () => {
    close()
    router.push({ name: 'SalesOut', query: { sourceId: props.orderId } })
}
const onCreateReceipt = () => {
    close()
    router.push({
        name: 'FinanceReceipt',
        query: { customerId: detail.value.customerId, sourceId: props.orderId },
    })
}
</script>

<style scoped>
.summary {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 32px;
  margin: 16px 0;
  padding: 12px 16px;
  background: #fafafa;
  border-radius: 4px;
}

.summary-item {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.summary-label {
  color: #666;
}

.summary-value {
  font-weight: 500;
}

.summary-value.strong {
  color: #cf1322;
  font-size: 16px;
}

.detail-table {
  margin-top: 8px;
}

.section-title {
  margin: 16px 0 8px;
  font-weight: 600;
}

.detail-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 16px;
}

.return-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 24px;
  margin-bottom: 8px;
  color: #666;
}
</style>
