<template>
  <a-modal
      :visible="visible"
      :title="billLabel + '详情'"
      width="1180px"
      :footer="null"
      @cancel="close"
  >
    <a-spin :spinning="loading">
      <template v-if="detail">
        <a-descriptions bordered size="small" :column="3">
          <a-descriptions-item label="单号">{{ detail.billNo || '-' }}</a-descriptions-item>
          <a-descriptions-item label="单据类型">{{ STOCK_BILL_TYPE[detail.billType] || '-' }}</a-descriptions-item>
          <a-descriptions-item label="业务日期">{{ formatDateTime(detail.bizDate) }}</a-descriptions-item>
          <a-descriptions-item label="仓库">{{ detail.depotName || '-' }}</a-descriptions-item>
          <a-descriptions-item v-if="detail.billType === 'TRANSFER'" label="调入仓">
            {{ detail.toDepotName || '-' }}
          </a-descriptions-item>
          <a-descriptions-item v-if="detail.billType === 'SALES_OUT'" label="来源单号">
            {{ detail.sourceNo || '-' }}
          </a-descriptions-item>
          <a-descriptions-item label="对方单位">{{ detail.partnerName || '-' }}</a-descriptions-item>
          <a-descriptions-item label="状态">
            <a-tag :color="statusOf(detail.status).color">{{ statusOf(detail.status).text }}</a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="审核时间">{{ formatDateTime(detail.auditTime) }}</a-descriptions-item>
          <a-descriptions-item label="创建时间">{{ formatDateTime(detail.createTime) }}</a-descriptions-item>
          <a-descriptions-item label="备注">{{ detail.remark || '-' }}</a-descriptions-item>
        </a-descriptions>

        <!-- 汇总 -->
        <div class="summary">
          <div class="summary-item">
            <span class="summary-label">总数量（基本单位）</span>
            <span class="summary-value">{{ formatQuantity(detail.totalQty) }}</span>
          </div>
          <div class="summary-item">
            <span class="summary-label">总金额</span>
            <span class="summary-value strong">{{ formatAmount(detail.totalAmount) }}</span>
          </div>
          <div class="summary-item">
            <span class="summary-label">总成本</span>
            <span class="summary-value">{{ formatAmount(detail.totalCostAmount) }}</span>
          </div>
        </div>

        <!-- 明细 -->
        <a-table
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
            <template v-else-if="column.key === 'baseQty'">{{ formatQuantity(record.baseQty) }}</template>
            <template v-else-if="column.key === 'price'">{{ formatAmount(record.price) }}</template>
            <template v-else-if="column.key === 'amount'">{{ formatAmount(record.amount) }}</template>
            <template v-else-if="column.key === 'costPrice'">{{ formatAmount(record.costPrice) }}</template>
            <template v-else-if="column.key === 'costAmount'">{{ formatAmount(record.costAmount) }}</template>
            <template v-else-if="column.key === 'specText'">{{ record.specText || '-' }}</template>
            <template v-else-if="column.key === 'bookQty'">{{ formatQuantity(record.bookQty) }}</template>
            <template v-else-if="column.key === 'actualQty'">{{ formatQuantity(record.actualQty) }}</template>
            <template v-else-if="column.key === 'diffQty'">{{ formatQuantity(record.diffQty) }}</template>
            <template v-else-if="column.key === 'remark'">{{ record.remark || '-' }}</template>
          </template>
        </a-table>

        <!-- 操作 -->
        <div class="footer-actions">
          <a-space>
            <template v-if="detail.status === '0'">
              <a-button @click="onEdit">编辑</a-button>
              <a-button @click="onAudit">审核</a-button>
              <a-button danger @click="onVoid">作废</a-button>
              <a-button danger @click="onDelete">删除</a-button>
            </template>
            <a-button v-else-if="detail.status === '1'" @click="onUnaudit">反审核</a-button>
            <a-button v-else-if="detail.status === '2'" danger @click="onDelete">删除</a-button>
            <a-button @click="close">关闭</a-button>
          </a-space>
        </div>
      </template>
      <a-empty v-else description="暂无数据" />
    </a-spin>
  </a-modal>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { message, Modal } from 'ant-design-vue'
import {
  auditStockBill,
  deleteStockBill,
  getStockBill,
  unauditStockBill,
  voidStockBill,
} from '@/api/warehouse/bill.js'
import { STOCK_BILL_STATUS, STOCK_BILL_TYPE } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  billId: { type: [Number, String], default: null },
  billLabel: { type: String, default: '单据' },
})

const emit = defineEmits(['update:visible', 'changed', 'edit'])

const loading = ref(false)
const detail = ref(null)

const items = computed(() => detail.value?.items || [])

const columns = computed(() => {
  const base = [
    { title: '行号', dataIndex: 'lineNo', key: 'lineNo', width: 60, align: 'center' },
    { title: '商品', dataIndex: 'productName', key: 'productName', width: 200 },
    { title: '规格', dataIndex: 'specText', key: 'specText', width: 150 },
    { title: '单位', dataIndex: 'unitName', key: 'unitName', width: 80 },
  ]
  if (detail.value?.billType === 'CHECK') {
    base.push(
      { title: '账面数量', dataIndex: 'bookQty', key: 'bookQty', width: 110, align: 'right' },
      { title: '实盘数量', dataIndex: 'actualQty', key: 'actualQty', width: 110, align: 'right' },
      { title: '盈亏', dataIndex: 'diffQty', key: 'diffQty', width: 100, align: 'right' },
    )
  } else {
    base.push(
      { title: '数量', dataIndex: 'qty', key: 'qty', width: 100, align: 'right' },
      { title: '基本数量', dataIndex: 'baseQty', key: 'baseQty', width: 100, align: 'right' },
      { title: '单价', dataIndex: 'price', key: 'price', width: 100, align: 'right' },
      { title: '金额', dataIndex: 'amount', key: 'amount', width: 110, align: 'right' },
    )
  }
  base.push(
    { title: '成本单价', dataIndex: 'costPrice', key: 'costPrice', width: 100, align: 'right' },
    { title: '成本金额', dataIndex: 'costAmount', key: 'costAmount', width: 110, align: 'right' },
    { title: '备注', dataIndex: 'remark', key: 'remark' },
  )
  return base
})

const formatDateTime = (value) => {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

const statusOf = (value) => {
  return STOCK_BILL_STATUS[value] || { text: '-', color: 'default' }
}

const close = () => {
  emit('update:visible', false)
}

const load = () => {
  if (!props.billId) {
    detail.value = null
    return
  }
  loading.value = true
  getStockBill(props.billId)
      .then(res => {
        detail.value = res.data.data
      })
      .catch(err => {
        console.log('库存单据详情加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
}

watch(() => props.visible, visible => {
  if (!visible) {
    return
  }
  detail.value = null
  load()
})

// ---------------- 状态操作 ----------------
const confirmAction = ({ title, content, okType, action, successText, closeAfter }) => {
  Modal.confirm({
    title,
    content,
    okText: '确定',
    cancelText: '取消',
    okType,
    onOk() {
      return action()
          .then(() => {
            message.success(successText)
            emit('changed')
            if (closeAfter) {
              close()
            } else {
              load()
            }
          })
          .catch(err => {
            console.log('库存单据操作失败', err)
          })
    },
  })
}

const onAudit = () => {
  confirmAction({
    title: '审核确认',
    content: `确定审核「${detail.value.billNo}」吗？审核后将更新库存。`,
    action: () => auditStockBill(detail.value.id),
    successText: '审核成功',
  })
}

const onUnaudit = () => {
  confirmAction({
    title: '反审核确认',
    content: `确定反审核「${detail.value.billNo}」吗？将冲销库存变动。`,
    action: () => unauditStockBill(detail.value.id),
    successText: '反审核成功',
  })
}

const onVoid = () => {
  confirmAction({
    title: '作废确认',
    content: `确定作废「${detail.value.billNo}」吗？作废后不可恢复。`,
    okType: 'danger',
    action: () => voidStockBill(detail.value.id),
    successText: '作废成功',
  })
}

const onDelete = () => {
  confirmAction({
    title: '删除确认',
    content: `确定删除「${detail.value.billNo}」吗？（软删除）`,
    okType: 'danger',
    action: () => deleteStockBill(detail.value.id),
    successText: '删除成功',
    closeAfter: true,
  })
}

const onEdit = () => {
  const id = detail.value.id
  close()
  emit('edit', id)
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

.footer-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
