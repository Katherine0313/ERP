<template>
  <a-modal :open="visible"
           @update:open="(v) => emit('update:visible', v)"
           :title="detail?.returnNo || '退货单详情'" width="1100px"
           :footer="null" :mask-closable="false">
    <a-spin :spinning="loading">
      <template v-if="detail">
        <a-descriptions :column="4" bordered size="small" class="mb-3">
          <a-descriptions-item label="退货单号">{{ detail.returnNo }}</a-descriptions-item>
          <a-descriptions-item label="原零售单号">{{ detail.sourceOrderNo || '无原单退货' }}</a-descriptions-item>
          <a-descriptions-item label="业务时间">{{ fDT(detail.bizDate) }}</a-descriptions-item>
          <a-descriptions-item label="经办人">{{ detail.salerName }}</a-descriptions-item>
          <a-descriptions-item label="退款方式">{{ RETAIL_REFUND_METHOD[detail.refundMethod] || detail.refundMethod }}</a-descriptions-item>
          <a-descriptions-item label="退款流水号">{{ detail.refundNo || '-' }}</a-descriptions-item>
          <a-descriptions-item label="退款时间">{{ fDT(detail.refundTime) }}</a-descriptions-item>
          <a-descriptions-item label="状态">
            <a-tag :color="tagOf(RETAIL_RETURN_STATUS, detail.status).color">
              {{ tagOf(RETAIL_RETURN_STATUS, detail.status).text }}
            </a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="退货件数">{{ fQty(detail.totalQty) }}</a-descriptions-item>
          <a-descriptions-item label="商品应退">{{ fAmt(detail.totalAmount) }}</a-descriptions-item>
          <a-descriptions-item label="优惠冲减">{{ fAmt(detail.discountAmount) }}</a-descriptions-item>
          <a-descriptions-item label="实退">{{ fAmt(detail.refundAmount) }}</a-descriptions-item>
          <a-descriptions-item label="成本金额">{{ fAmt(detail.costAmount) }}</a-descriptions-item>
          <a-descriptions-item label="审核人">{{ detail.auditBy ? detail.auditBy : '-' }}</a-descriptions-item>
          <a-descriptions-item label="审核时间">{{ fDT(detail.auditTime) }}</a-descriptions-item>
          <a-descriptions-item label="备注" :span="4">{{ detail.remark || '-' }}</a-descriptions-item>
        </a-descriptions>

        <a-table :columns="columns" :data-source="items" size="small" :pagination="false" bordered>
          <template #bodyCell="{ column, record }">
            <template v-if="['qty','baseQty'].includes(column.dataIndex)">{{ fQty(record[column.dataIndex]) }}</template>
            <template v-else-if="column.dataIndex !== 'lineNo'">{{ fAmt(record[column.dataIndex]) }}</template>
          </template>
        </a-table>

        <div class="mt-3 flex justify-between">
          <a-button @click="emit('update:visible', false)">关闭</a-button>
          <a-space>
            <a-button v-if="isDraft" type="primary" @click="onEdit">编辑</a-button>
            <a-button v-if="isDraft" type="primary" @click="confirm('审核确认', '审核后将回补库存', doAudit)">审核</a-button>
            <a-button v-if="isAudited" @click="confirm('反审核确认', '将扣回库存，已再次售出时将拒绝', doUnaudit)">反审核</a-button>
            <a-button v-if="isDraft" danger @click="confirm('作废确认', '作废后不可恢复', doVoid)">作废</a-button>
            <a-button v-if="isDraft" danger @click="confirm('删除确认', '确认删除此草稿？（软删）', doDelete)">删除</a-button>
            <a-button type="primary" @click="emit('print', props.returnId)">打印小票</a-button>
          </a-space>
        </div>
      </template>
    </a-spin>
  </a-modal>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { message, Modal } from 'ant-design-vue'
import {
    auditRetailReturn,
    deleteRetailReturn,
    getRetailReturn,
    unauditRetailReturn,
    voidRetailReturn,
} from '@/api/retail/return.js'
import { RETAIL_RETURN_STATUS, RETAIL_REFUND_METHOD } from '@/utils/dict.js'

const props = defineProps({
    visible: { type: Boolean, default: false },
    returnId: { type: [Number, String], default: null },
})
const emit = defineEmits(['update:visible', 'saved', 'edit', 'print'])

const loading = ref(false)
const detail = ref(null)

const items = computed(() => detail.value?.items || [])

const columns = [
    { title: '行号', dataIndex: 'lineNo', width: 60, align: 'center' },
    { title: '商品', dataIndex: 'productName', width: 200 },
    { title: '规格', dataIndex: 'specText', width: 140 },
    { title: '单位', dataIndex: 'unitName', width: 80, align: 'center' },
    { title: '数量', dataIndex: 'qty', width: 90, align: 'right' },
    { title: '基本数量', dataIndex: 'baseQty', width: 100, align: 'right' },
    { title: '原单价', dataIndex: 'price', width: 100, align: 'right' },
    { title: '行应退', dataIndex: 'amount', width: 100, align: 'right' },
    { title: '优惠冲减', dataIndex: 'discountAmount', width: 100, align: 'right' },
    { title: '分摊实退', dataIndex: 'refundAmount', width: 110, align: 'right' },
    { title: '成本价', dataIndex: 'costPrice', width: 90, align: 'right' },
    { title: '成本金额', dataIndex: 'costAmount', width: 110, align: 'right' },
]

const fAmt = (v) => (v == null ? '-' : Number(v).toFixed(2))
const fQty = (v) => (v == null ? '-' : Number(v).toFixed(4))
const fDT = (v) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-')
const tagOf = (dict, v) => dict[v] || { text: v, color: 'default' }

const load = () => {
    if (!props.returnId) return
    loading.value = true
    getRetailReturn(props.returnId)
        .then(res => {
            detail.value = res.data.data
        })
        .catch(err => {
            console.log('零售退货单详情加载失败', err)
        })
        .finally(() => {
            loading.value = false
        })
}

watch(() => props.visible, (v) => { if (v) load() })
watch(() => props.returnId, () => { if (props.visible) load() })

const confirm = (title, content, ok) => {
    Modal.confirm({
        title,
        content,
        okText: '确定',
        cancelText: '取消',
        okType: 'danger',
        onOk() {
            return ok()
                .then(() => {
                    message.success('操作成功')
                    load()
                    emit('saved')
                })
                .catch(err => {
                    message.error('操作失败')
                    console.log('零售退货单操作失败', err)
                })
        },
    })
}

const isDraft = computed(() => detail.value?.status === '0')
const isAudited = computed(() => detail.value?.status === '1')

// 状态操作：do* 返回请求 Promise，由 confirm 统一处理成功/失败
const doAudit = () => auditRetailReturn(props.returnId)
const doUnaudit = () => unauditRetailReturn(props.returnId)
const doVoid = () => voidRetailReturn(props.returnId)
const doDelete = () => deleteRetailReturn(props.returnId)

const onEdit = () => {
    emit('edit', props.returnId)
    emit('update:visible', false)
}
</script>

<style scoped>
.mb-3 { margin-bottom: 12px; }
.mt-3 { margin-top: 12px; }
.flex { display: flex; }
.justify-between { justify-content: space-between; }
</style>
