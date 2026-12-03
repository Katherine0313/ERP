<template>
  <a-modal
      :visible="visible"
      title="零售单详情"
      width="1180px"
      :footer="null"
      @cancel="close"
  >
    <a-spin :spinning="loading">
      <template v-if="detail">
        <a-descriptions bordered size="small" :column="3">
          <a-descriptions-item label="单号">{{ detail.orderNo || '-' }}</a-descriptions-item>
          <a-descriptions-item label="业务时间">{{ formatDateTime(detail.bizDate) }}</a-descriptions-item>
          <a-descriptions-item label="收银员">{{ detail.salerName || '-' }}</a-descriptions-item>
          <a-descriptions-item label="客户">{{ detail.customerName || '散客' }}</a-descriptions-item>
          <a-descriptions-item label="收款方式">{{ RETAIL_PAY_METHOD[detail.payMethod] || '-' }}</a-descriptions-item>
          <a-descriptions-item label="第三方流水号">{{ detail.transactionNo || '-' }}</a-descriptions-item>
          <a-descriptions-item label="状态">
            <a-tag :color="statusOf(detail.status).color">{{ statusOf(detail.status).text }}</a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="审核时间">{{ formatDateTime(detail.auditTime) }}</a-descriptions-item>
          <a-descriptions-item label="创建时间">{{ formatDateTime(detail.createTime) }}</a-descriptions-item>
          <a-descriptions-item label="备注">{{ detail.remark || '-' }}</a-descriptions-item>
        </a-descriptions>

        <!-- 金额汇总 -->
        <div class="summary">
          <div class="summary-item">
            <span class="summary-label">件数</span>
            <span class="summary-value">{{ formatQuantity(detail.totalQty) }}</span>
          </div>
          <div class="summary-item">
            <span class="summary-label">商品合计</span>
            <span class="summary-value">{{ formatAmount(detail.totalAmount) }}</span>
          </div>
          <div class="summary-item">
            <span class="summary-label">整单优惠</span>
            <span class="summary-value">{{ formatAmount(detail.discountAmount) }}</span>
          </div>
          <div class="summary-item">
            <span class="summary-label">应收</span>
            <span class="summary-value strong">{{ formatAmount(detail.receivableAmount) }}</span>
          </div>
          <div class="summary-item">
            <span class="summary-label">实收</span>
            <span class="summary-value">{{ formatAmount(detail.paidAmount) }}</span>
          </div>
          <div class="summary-item">
            <span class="summary-label">找零</span>
            <span class="summary-value">{{ formatAmount(detail.changeAmount) }}</span>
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
            <template v-else-if="column.key === 'discountAmount'">{{ formatAmount(record.discountAmount) }}</template>
            <template v-else-if="column.key === 'amount'">{{ formatAmount(record.amount) }}</template>
            <template v-else-if="column.key === 'costPrice'">{{ formatAmount(record.costPrice) }}</template>
            <template v-else-if="column.key === 'costAmount'">{{ formatAmount(record.costAmount) }}</template>
            <template v-else-if="column.key === 'specText'">{{ record.specText || '-' }}</template>
            <template v-else-if="column.key === 'remark'">{{ record.remark || '-' }}</template>
          </template>
        </a-table>

        <!-- 改价记录 -->
        <div v-if="priceLogs.length" class="price-logs">
          <a-divider orientation="left" style="font-size:13px">改价记录</a-divider>
          <a-table :columns="priceLogColumns" :data-source="priceLogs" :pagination="false"
                   :row-key="(record, index) => index" size="small" bordered>
            <template #bodyCell="{ column, record }">
              <template v-if="column.dataIndex === 'originPrice'">{{ formatAmount(record.originPrice) }}</template>
              <template v-else-if="column.dataIndex === 'newPrice'">
                <span style="color:#cf1322">{{ formatAmount(record.newPrice) }}</span>
              </template>
              <template v-else-if="column.dataIndex === 'opTime'">{{ formatDateTime(record.opTime) }}</template>
            </template>
          </a-table>
        </div>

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
            <a-button type="primary" @click="emit('print', detail.id)">打印小票</a-button>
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
    auditRetailOrder,
    deleteRetailOrder,
    getRetailOrder,
    unauditRetailOrder,
    voidRetailOrder,
} from '@/api/retail/order.js'
import { RETAIL_ORDER_STATUS, RETAIL_PAY_METHOD } from '@/utils/dict.js'
import { formatAmount, formatQuantity } from '@/utils/number.js'

const props = defineProps({
    visible: { type: Boolean, default: false },
    orderId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'changed', 'edit', 'print'])

const loading = ref(false)
const detail = ref(null)

const items = computed(() => detail.value?.items || [])

const columns = [
    { title: '行号', dataIndex: 'lineNo', key: 'lineNo', width: 60, align: 'center' },
    { title: '商品', dataIndex: 'productName', key: 'productName', width: 200 },
    { title: '规格', dataIndex: 'specText', key: 'specText', width: 150 },
    { title: '单位', dataIndex: 'unitName', key: 'unitName', width: 80 },
    { title: '数量', dataIndex: 'qty', key: 'qty', width: 100, align: 'right' },
    { title: '基本数量', dataIndex: 'baseQty', key: 'baseQty', width: 100, align: 'right' },
    { title: '单价', dataIndex: 'price', key: 'price', width: 100, align: 'right' },
    { title: '行优惠', dataIndex: 'discountAmount', key: 'discountAmount', width: 100, align: 'right' },
    { title: '金额', dataIndex: 'amount', key: 'amount', width: 110, align: 'right' },
    { title: '成本价', dataIndex: 'costPrice', key: 'costPrice', width: 100, align: 'right' },
    { title: '成本金额', dataIndex: 'costAmount', key: 'costAmount', width: 110, align: 'right' },
    { title: '备注', dataIndex: 'remark', key: 'remark' },
]

const priceLogColumns = [
    { title: 'SKU', dataIndex: 'skuCode', width: 140 },
    { title: '商品', dataIndex: 'productName', width: 220 },
    { title: '系统零售价', dataIndex: 'originPrice', width: 120, align: 'right' },
    { title: '成交价', dataIndex: 'newPrice', width: 120, align: 'right' },
    { title: '操作人', dataIndex: 'operatorName', width: 120 },
    { title: '时间', dataIndex: 'opTime', width: 170 },
]

const priceLogs = computed(() => detail.value?.priceChangeLogs || [])

const formatDateTime = (value) => {
    return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-'
}

const statusOf = (value) => {
    return RETAIL_ORDER_STATUS[value] || { text: '-', color: 'default' }
}

const close = () => {
    emit('update:visible', false)
}

const load = () => {
    if (!props.orderId) {
        detail.value = null
        return
    }
    loading.value = true
    getRetailOrder(props.orderId)
        .then(res => {
            detail.value = res.data.data
        })
        .catch(err => {
            console.log('零售单详情加载失败', err)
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
                    message.error('操作失败')
                    console.log('零售单操作失败', err)
                })
        },
    })
}

const onAudit = () => {
    confirmAction({
        title: '审核确认',
        content: `确定审核零售单「${detail.value.orderNo}」吗？审核后将扣减库存。`,
        action: () => auditRetailOrder(detail.value.id),
        successText: '审核成功',
    })
}

const onUnaudit = () => {
    confirmAction({
        title: '反审核确认',
        content: `确定反审核零售单「${detail.value.orderNo}」吗？将回补库存。`,
        action: () => unauditRetailOrder(detail.value.id),
        successText: '反审核成功',
    })
}

const onVoid = () => {
    confirmAction({
        title: '作废确认',
        content: `确定作废零售单「${detail.value.orderNo}」吗？作废后不可恢复。`,
        okType: 'danger',
        action: () => voidRetailOrder(detail.value.id),
        successText: '作废成功',
    })
}

const onDelete = () => {
    confirmAction({
        title: '删除确认',
        content: `确定要删除零售单「${detail.value.orderNo}」吗？（软删除）`,
        okType: 'danger',
        action: () => deleteRetailOrder(detail.value.id),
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
