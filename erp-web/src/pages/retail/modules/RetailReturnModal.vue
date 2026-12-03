<template>
  <a-modal :open="visible"
           @update:open="(v) => emit('update:visible', v)"
           :title="isNew ? '新建退货单' : '编辑退货单'"
           width="1200px"
           :mask-closable="false"
           :confirm-loading="submitting"
           :footer="null">
    <a-spin :spinning="sourceLoading" tip="查询原单...">
      <!-- 退货来源（仅新建且开关开启时可切换） -->
      <div v-if="isNew && allowNoSource" class="mb-3">
        <a-radio-group v-model:value="sourceType" button-style="solid">
          <a-radio-button value="ORDER">原单退货</a-radio-button>
          <a-radio-button value="NONE">无原单退货</a-radio-button>
        </a-radio-group>
        <span v-if="isNoSource" class="text-muted text-xs" style="margin-left:12px">
          无原单退货按商品当前零售价退款，不校验原单
        </span>
      </div>

      <!-- 原单查询 -->
      <a-card v-if="!isNoSource" size="small" title="原零售单" class="mb-3">
        <div class="flex gap-2">
          <a-input v-model:value="sourceOrderNoInput" placeholder="输入小票号 / 原零售单号后回车查询"
                   style="width: 360px" @pressEnter="querySourceOrder"/>
          <a-button type="primary" @click="querySourceOrder">查询</a-button>
        </div>
        <div v-if="sourceOrder" class="mt-2 source-summary">
          <a-descriptions :column="4" bordered size="small">
            <a-descriptions-item label="原单号">{{ sourceOrder.orderNo }}</a-descriptions-item>
            <a-descriptions-item label="业务时间">{{ sourceOrder.bizDate }}</a-descriptions-item>
            <a-descriptions-item label="收银员">{{ sourceOrder.salerName }}</a-descriptions-item>
            <a-descriptions-item label="原收款方式">{{ sourceOrder.payMethod }}</a-descriptions-item>
            <a-descriptions-item label="原实收">{{ Number(sourceOrder.paidAmount).toFixed(2) }}</a-descriptions-item>
            <a-descriptions-item label="已退合计">{{ Number(sourceOrder.auditedRefundAmount).toFixed(2) }}</a-descriptions-item>
            <a-descriptions-item label="可退金额上限" :span="2">
              <span style="color: #faad14">{{ Number(sourceOrder.refundableAmount).toFixed(2) }}</span>
            </a-descriptions-item>
          </a-descriptions>
        </div>
      </a-card>

      <!-- 无原单：手工选商品 -->
      <a-card v-if="isNoSource" size="small" title="选择商品" class="mb-3">
        <div class="flex gap-2">
          <a-input v-model:value="skuKeyword" placeholder="输入 SKU 编码 / 条码 / 商品名称后回车搜索"
                   style="width: 360px" @pressEnter="onSkuSearch"/>
          <a-button type="primary" :loading="skuSearching" @click="onSkuSearch">搜索</a-button>
        </div>
        <a-select v-if="skuOptions.length" style="width: 460px; margin-top: 8px"
                  placeholder="选择要退货的商品" show-search :filter-option="false"
                  :options="skuOptions.map(o => ({
                    value: o.skuId,
                    label: `${o.skuCode} ${o.productName}${o.specText ? ' / ' + o.specText : ''}（¥${Number(o.retailPrice || 0).toFixed(2)}）`,
                  }))"
                  @change="addSkuRow"/>
        <div v-else class="text-muted text-xs mt-2">按当前零售价退款，不校验原单与退款上限</div>
      </a-card>

      <!-- 表头 -->
      <a-card size="small" title="退货信息" class="mb-3">
        <a-form layout="inline" :model="form" class="gap-2">
          <a-form-item label="业务时间">
            <a-date-picker v-model:value="form.bizDate" show-time format="YYYY-MM-DD HH:mm:ss"/>
          </a-form-item>
          <a-form-item label="经办人">
            <a-select v-model:value="form.salerId"
                      :options="salerOptions.map(s => ({ value: s.id, label: s.name }))"
                      placeholder="请选择" style="width: 160px" allow-clear/>
          </a-form-item>
          <a-form-item label="退款方式">
            <a-select v-model:value="form.refundMethod" :options="refundMethodOptions" style="width: 120px"/>
          </a-form-item>
          <a-form-item v-if="needRefundNo" label="退款流水号">
            <a-input v-model:value="form.refundNo" placeholder="必填" style="width: 200px"/>
          </a-form-item>
          <a-form-item label="备注">
            <a-input v-model:value="form.remark" style="width: 220px" placeholder="选填"/>
          </a-form-item>
        </a-form>
      </a-card>

      <!-- 退货明细 -->
      <a-card v-if="!isNoSource" size="small" title="退货明细" class="mb-3">
        <a-table :columns="[
          { title: '商品', dataIndex: 'productName', width: 200 },
          { title: '规格', dataIndex: 'specText', width: 140 },
          { title: '原单位', dataIndex: 'unitName', width: 90, align: 'center' },
          { title: '原数量', dataIndex: 'soldQty', width: 80, align: 'right' },
          { title: '原已退', dataIndex: 'returnedBaseQty', width: 90, align: 'right' },
          { title: '可退数量', dataIndex: 'returnableQty', width: 100, align: 'right' },
          { title: '退货数量', dataIndex: 'qty', width: 140, align: 'center' },
          { title: '原净价', dataIndex: 'netPrice', width: 100, align: 'right' },
          { title: '应退金额', dataIndex: 'amount', width: 110, align: 'right' },
        ]" :data-source="rows" row-key="sourceItemId" size="small" :pagination="false" bordered>
          <template #bodyCell="{ column, record }">
            <template v-if="column.dataIndex === 'qty'">
              <a-input-number v-model:value="record.qty" :min="0" :max="Number(record.returnableQty || 0)"
                               :precision="4" :step="1" @change="onQtyChange(record)"
                               :status="record.qty && Number(record.qty) > Number(record.returnableQty) ? 'error' : ''"/>
            </template>
            <template v-else-if="['soldQty','returnedBaseQty','returnableQty','netPrice','amount'].includes(column.dataIndex)">
              {{ record[column.dataIndex] != null ? Number(record[column.dataIndex]).toFixed(column.dataIndex === 'netPrice' ? 2 : 2) : '-' }}
            </template>
          </template>
          <template #emptyText>
            <div v-if="!sourceOrder">请先查询原零售单</div>
            <div v-else>原单没有可退商品</div>
          </template>
        </a-table>
      </a-card>

      <!-- 无原单退货明细 -->
      <a-card v-if="isNoSource" size="small" title="退货明细" class="mb-3">
        <a-table :columns="[
          { title: 'SKU', dataIndex: 'skuCode', width: 140 },
          { title: '商品', dataIndex: 'productName', width: 220 },
          { title: '规格', dataIndex: 'specText', width: 140 },
          { title: '单位', dataIndex: 'unitName', width: 90, align: 'center' },
          { title: '零售价', dataIndex: 'unitPrice', width: 110, align: 'right' },
          { title: '退货数量', dataIndex: 'qty', width: 150, align: 'center' },
          { title: '应退金额', dataIndex: 'amount', width: 120, align: 'right' },
          { title: '操作', key: 'action', width: 80, align: 'center' },
        ]" :data-source="noSourceRows" row-key="skuId" size="small" :pagination="false" bordered>
          <template #bodyCell="{ column, record }">
            <template v-if="column.dataIndex === 'qty'">
              <a-input-number v-model:value="record.qty" :min="0" :precision="4" :step="1"
                              @change="recalcNoSource"/>
            </template>
            <template v-else-if="column.dataIndex === 'unitPrice'">{{ Number(record.unitPrice || 0).toFixed(2) }}</template>
            <template v-else-if="column.dataIndex === 'amount'">{{ Number(record.amount || 0).toFixed(2) }}</template>
            <template v-else-if="column.key === 'action'">
              <a-button type="link" size="small" danger @click="removeSkuRow(record)">删除</a-button>
            </template>
          </template>
          <template #emptyText>请先搜索并添加商品</template>
        </a-table>
      </a-card>

      <!-- 结算 -->
      <a-card size="small" title="结算" class="mb-3">
        <a-descriptions :column="6" bordered size="small">
          <a-descriptions-item label="退货件数">{{ (isNoSource ? noSourceRows : rows).reduce((s, r) => s + (Number(r.qty) || 0), 0).toFixed(4) }}</a-descriptions-item>
          <a-descriptions-item label="商品应退合计">{{ Number(form.totalAmount || 0).toFixed(2) }}</a-descriptions-item>
          <a-descriptions-item label="优惠冲减">{{ Number(form.discountAmount || 0).toFixed(2) }}</a-descriptions-item>
          <a-descriptions-item label="应退金额" :span="2">
            <strong style="color: #1677ff">{{ Number(form.expectRefund || 0).toFixed(2) }}</strong>
          </a-descriptions-item>
          <a-descriptions-item v-if="!isNoSource" label="可退上限">{{ Number(sourceOrder?.refundableAmount || 0).toFixed(2) }}</a-descriptions-item>
        </a-descriptions>
        <div class="mt-2 flex items-center gap-3">
          <span>实退金额：</span>
          <a-input-number v-model:value="form.refundAmount" :min="0" :precision="2" :step="0.01"
                           :disabled="!isCash" style="width: 140px"/>
          <span v-if="!isCash" class="text-muted text-xs">非现金必须等于应退合计</span>
        </div>
      </a-card>

      <div class="flex justify-end gap-2">
        <a-button @click="emit('update:visible', false)">取消</a-button>
        <a-button :loading="submitting" @click="submit('draft')">保存草稿</a-button>
        <a-button type="primary" danger :loading="submitting" @click="submit('audit')">保存并审核</a-button>
      </div>
    </a-spin>
  </a-modal>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { message } from 'ant-design-vue'
import {
    addRetailReturn,
    auditRetailReturn,
    getRetailReturn,
    getRetailReturnAvailableItems,
    getRetailReturnConfig,
    getRetailReturnSourceOrder,
    updateRetailReturn,
} from '@/api/retail/return.js'
import { searchRetailSku } from '@/api/retail/order.js'
import { listSaler } from '@/api/basic/saler.js'
import { RETAIL_REFUND_METHOD } from '@/utils/dict.js'

const props = defineProps({
    visible: { type: Boolean, default: false },
    returnId: { type: [Number, String], default: null },
})
const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const salerOptions = ref([])
const sourceLoading = ref(false)
const sourceOrderNoInput = ref('')

const sourceOrder = ref(null)     // RetailReturnSourceOrderVO
const availableRows = ref([])      // RetailReturnAvailableItemVO 原始可退行
const rows = ref([])               // 可编辑的当前退货行（基于 availableRows 深拷贝 + 本次数量）

// 无原单退货
const sourceType = ref('ORDER')    // ORDER / NONE
const allowNoSource = ref(false)
const configLoaded = ref(false)
const skuKeyword = ref('')
const skuSearching = ref(false)
const skuOptions = ref([])
const noSourceRows = ref([])

const isNoSource = computed(() => sourceType.value === 'NONE')

const form = reactive({
    bizDate: null,
    salerId: undefined,
    refundMethod: 'CASH',
    refundNo: '',
    refundAmount: 0,
    remark: '',
    sourceOrderId: null,
})
const clientRequestId = ref(null)

const isNew = computed(() => !props.returnId)
const isCash = computed(() => form.refundMethod === 'CASH')
const needRefundNo = computed(() => form.refundMethod === 'WECHAT' || form.refundMethod === 'ALIPAY')
const refundMethodOptions = Object.keys(RETAIL_REFUND_METHOD).map(v => ({
    value: v, label: RETAIL_REFUND_METHOD[v],
}))

// 每行已退合计中，其它单据的部分；本次编辑时排除本 returnId
const loadFilterOptions = () => {
    if (salerOptions.value.length) return Promise.resolve()
    return listSaler().then(res => {
        salerOptions.value = res.data.data || []
    })
}

const resetForm = () => {
    form.bizDate = dayjs()
    form.salerId = undefined
    form.refundMethod = 'CASH'
    form.refundNo = ''
    form.refundAmount = 0
    form.remark = ''
    form.sourceOrderId = null
    sourceOrderNoInput.value = ''
    sourceOrder.value = null
    availableRows.value = []
    rows.value = []
    sourceType.value = 'ORDER'
    noSourceRows.value = []
    skuKeyword.value = ''
    skuOptions.value = []
    form.totalAmount = 0
    form.discountAmount = 0
    form.expectRefund = 0
    clientRequestId.value = isNew.value ? crypto.randomUUID() : null
}

const loadConfig = () => {
    if (configLoaded.value) return Promise.resolve()
    return getRetailReturnConfig()
        .then(res => {
            allowNoSource.value = !!res.data.data?.allowNoSource
        })
        .catch(() => { /* 取不到就当关闭 */ })
        .then(() => {
            configLoaded.value = true
        })
}

const onSkuSearch = () => {
    const kw = skuKeyword.value?.trim()
    if (!kw) return
    skuSearching.value = true
    searchRetailSku(kw)
        .then(res => {
            skuOptions.value = res.data.data || []
        })
        .catch(err => {
            console.log('SKU 搜索失败', err)
        })
        .finally(() => {
            skuSearching.value = false
        })
}

const addSkuRow = (skuId) => {
    const opt = skuOptions.value.find(o => o.skuId === skuId)
    if (!opt) return
    if (noSourceRows.value.some(r => r.skuId === skuId)) {
        message.warning('该商品已在退货明细中')
        return
    }
    noSourceRows.value.push({
        skuId: opt.skuId,
        skuCode: opt.skuCode,
        productName: opt.productName,
        specText: opt.specText,
        unitId: opt.unitId,
        unitName: opt.unitName,
        ratio: Number(opt.ratio || 1),
        retailPrice: Number(opt.retailPrice || 0),
        qty: 1,
        amount: 0,
    })
    skuKeyword.value = ''
    skuOptions.value = []
    recalcNoSource()
}

const removeSkuRow = (row) => {
    noSourceRows.value = noSourceRows.value.filter(r => r.skuId !== row.skuId)
    recalcNoSource()
}

const recalcNoSource = () => {
    let sum = 0
    for (const r of noSourceRows.value) {
        // 与后端一致：单价直接取该单位零售价，不再乘换算比例
        const unitPrice = Number(r.retailPrice || 0)
        r.unitPrice = unitPrice
        r.amount = Number(r.qty || 0) * unitPrice
        sum += r.amount
    }
    form.totalAmount = sum
    form.discountAmount = 0
    form.expectRefund = Math.max(0, sum)
    if (!isCash.value) {
        form.refundAmount = Number(form.expectRefund).toFixed(2)
    } else if (!form.refundAmount || Number(form.refundAmount) > Number(form.expectRefund)) {
        form.refundAmount = Number(form.expectRefund).toFixed(2)
    }
}

const deepCloneAvailable = (list) => {
    return list.map(r => ({
        ...r,
        qty: 0,
        amount: 0,
    }))
}

const querySourceOrder = () => {
    const no = sourceOrderNoInput.value?.trim()
    if (!no) {
        message.warning('请输入小票号')
        return
    }
    sourceLoading.value = true
    getRetailReturnSourceOrder(no)
        .then(res => {
            sourceOrder.value = res.data.data
            form.sourceOrderId = sourceOrder.value.orderId
            form.salerId = form.salerId || sourceOrder.value.salerId
            form.refundMethod = form.refundMethod || sourceOrder.value.payMethod || 'CASH'
            return getRetailReturnAvailableItems(sourceOrder.value.orderId, props.returnId || null)
        })
        .then(availRes => {
            availableRows.value = availRes.data.data
            rows.value = deepCloneAvailable(availableRows.value)
            recalcAmount()
        })
        .catch(() => { /* request 层已 toast */ })
        .finally(() => {
            sourceLoading.value = false
        })
}

const recalcAmount = () => {
    // 每行 amount = netPrice * qty（按录入单位），基于当前 sourceOrder.total_qty 比例分摊整单优惠
    const order = sourceOrder.value
    if (!order) return
    const orderDiscount = Number(order.discountAmount || 0)
    const totalQty = Number(order.totalQty || 0) || 1
    let sumAmount = 0
    let sumDiscount = 0
    for (const r of rows.value) {
        if (!r.qty) { r.amount = 0; r.rowDiscount = 0; r.rowRefund = 0; continue }
        const baseQty = Number(r.qty) * Number(r.ratio || 1)
        r.amount = Number(r.netPrice || 0) * baseQty
        r.rowDiscount = orderDiscount * (baseQty / totalQty)
        sumAmount += r.amount
        sumDiscount += r.rowDiscount
    }
    form.totalAmount = sumAmount
    form.discountAmount = sumDiscount
    form.expectRefund = Math.max(0, sumAmount - sumDiscount)
    // 只有现金允许手动调整，非现金锁定
    if (!isCash.value) {
        form.refundAmount = Number(form.expectRefund).toFixed(2)
    } else if (!form.refundAmount || Number(form.refundAmount) > Number(form.expectRefund)) {
        form.refundAmount = Number(form.expectRefund).toFixed(2)
    }
    // 每行分摊实退
    const totalRefund = Number(form.refundAmount || 0)
    let allocated = 0
    const nonZero = rows.value.filter(r => Number(r.amount) > 0)
    nonZero.forEach((r, i) => {
        if (i < nonZero.length - 1) {
            r.rowRefund = totalRefund * (r.amount / sumAmount)
            allocated += r.rowRefund
        } else {
            r.rowRefund = totalRefund - allocated
        }
    })
}

const onQtyChange = (row) => {
    if (row.qty && Number(row.qty) > Number(row.returnableQty)) {
        row.qty = row.returnableQty
    }
    if (row.qty && Number(row.qty) < 0) row.qty = 0
    recalcAmount()
}

// 编辑回填
const loadDetail = () => {
    return getRetailReturn(props.returnId)
        .then(res => {
            const d = res.data.data
            form.bizDate = dayjs(d.bizDate)
            form.salerId = d.salerId
            form.refundMethod = d.refundMethod
            form.refundNo = d.refundNo
            form.refundAmount = Number(d.refundAmount).toFixed(2)
            form.remark = d.remark
            form.sourceOrderId = d.sourceOrderId
            sourceOrderNoInput.value = d.sourceOrderNo
            sourceType.value = d.sourceType === 'NONE' ? 'NONE' : 'ORDER'
            if (sourceType.value === 'NONE') {
                noSourceRows.value = (d.items || []).map(it => ({
                    skuId: it.skuId,
                    skuCode: it.skuCode,
                    productName: it.productName,
                    specText: it.specText,
                    unitId: it.unitId,
                    unitName: it.unitName,
                    ratio: Number(it.ratio || 1),
                    retailPrice: Number(it.price || 0),
                    qty: Number(it.qty || 0),
                    amount: Number(it.amount || 0),
                }))
                recalcNoSource()
                return null
            }
            // 同时拉原单摘要和可退行（本单据仍算可退）
            return getRetailReturnSourceOrder(d.sourceOrderNo)
                .then(soRes => {
                    sourceOrder.value = soRes.data.data
                    return getRetailReturnAvailableItems(d.sourceOrderId, props.returnId)
                })
                .then(availRes => ({ availRes, d }))
        })
        .then(result => {
            if (!result) return
            const { availRes, d } = result
            availableRows.value = availRes.data.data
            rows.value = deepCloneAvailable(availableRows.value)
            // 按原 return 的 items 回填本次数量
            const srcMap = {}
            for (const it of d.items || []) srcMap[it.sourceItemId] = Number(it.qty)
            for (const r of rows.value) {
                if (srcMap[r.sourceItemId] != null) r.qty = srcMap[r.sourceItemId]
            }
            recalcAmount()
        })
        .catch(err => {
            console.log('零售退货单详情加载失败', err)
        })
}

// 弹窗打开时：加载下拉与配置，再回填详情或重置表单
watch(() => props.visible, v => {
    if (!v) return
    loadFilterOptions()
        .then(loadConfig)
        .then(() => (props.returnId ? loadDetail() : resetForm()))
        .catch(err => {
            console.log('零售退货单弹窗数据加载失败', err)
        })
})

watch(() => form.refundMethod, () => {
    form.refundNo = ''
    if (isNoSource.value) {
        recalcNoSource()
    } else {
        recalcAmount()
    }
})

watch(sourceType, () => {
    form.refundAmount = 0
    form.refundNo = ''
    form.totalAmount = 0
    form.discountAmount = 0
    form.expectRefund = 0
    if (isNoSource.value) {
        sourceOrder.value = null
        availableRows.value = []
        rows.value = []
        form.sourceOrderId = null
        sourceOrderNoInput.value = ''
        recalcNoSource()
    } else {
        noSourceRows.value = []
        skuKeyword.value = ''
        skuOptions.value = []
    }
})

const validate = () => {
    if (isNoSource.value) {
        const active = noSourceRows.value.filter(r => Number(r.qty) > 0)
        if (!active.length) { message.error('请至少添加一件退货商品'); return false }
        if (!isCash.value && Math.abs(Number(form.refundAmount) - Number(form.expectRefund)) > 0.01) {
            message.error('非现金退款金额必须等于应退合计'); return false
        }
        if (Number(form.refundAmount) > Number(form.expectRefund) + 0.001) {
            message.error('现金退款金额不能超过应退合计'); return false
        }
        if (needRefundNo.value && !form.refundNo) { message.error('微信/支付宝必须填写退款流水号'); return false }
        return true
    }
    if (!form.sourceOrderId) { message.error('请先查询原零售单'); return false }
    const active = rows.value.filter(r => Number(r.qty) > 0)
    if (!active.length) { message.error('请至少选择一件退货商品'); return false }
    if (!isCash.value && Math.abs(Number(form.refundAmount) - Number(form.expectRefund)) > 0.01) {
        message.error('非现金退款金额必须等于应退合计'); return false
    }
    if (Number(form.refundAmount) > Number(sourceOrder.value.refundableAmount) + 0.001) {
        message.error('退款金额超过原单可退上限'); return false
    }
    if (needRefundNo.value && !form.refundNo) { message.error('微信/支付宝必须填写退款流水号'); return false }
    return true
}

const submit = (mode) => {
    if (!validate()) return
    submitting.value = true
    const isNone = isNoSource.value
    const payload = {
        sourceType: isNone ? 'NONE' : 'ORDER',
        sourceOrderId: isNone ? null : form.sourceOrderId,
        bizDate: form.bizDate.isValid() ? form.bizDate.format('YYYY-MM-DDTHH:mm:ss') : null,
        salerId: form.salerId,
        refundMethod: form.refundMethod,
        refundNo: form.refundNo || null,
        refundAmount: Number(form.refundAmount),
        remark: form.remark || '',
        clientRequestId: clientRequestId.value,
        auditImmediately: mode === 'audit',
        items: isNone
            ? noSourceRows.value.filter(r => Number(r.qty) > 0).map(r => ({
                skuId: r.skuId,
                unitId: r.unitId,
                qty: Number(r.qty),
                remark: '',
            }))
            : rows.value.filter(r => Number(r.qty) > 0).map(r => ({
                sourceItemId: r.sourceItemId,
                unitId: r.unitId,
                qty: Number(r.qty),
                remark: '',
            })),
    }
    const request = props.returnId
        ? updateRetailReturn(props.returnId, payload)
            .then(() => (mode === 'audit' ? auditRetailReturn(props.returnId) : null))
        : addRetailReturn(payload)
    request
        .then(() => {
            message.success(mode === 'audit' ? '保存并审核成功' : '保存成功')
            emit('saved')
            emit('update:visible', false)
        })
        .catch(err => {
            message.error('保存失败')
            console.log('零售退货单保存失败', err)
        })
        .finally(() => {
            submitting.value = false
        })
}
</script>

<style scoped>
.mb-3 { margin-bottom: 12px; }
.mt-2 { margin-top: 8px; }
.flex { display: flex; }
.gap-2 { gap: 8px; }
.gap-3 { gap: 12px; }
.justify-end { justify-content: flex-end; }
.text-muted { color: #999; }
.text-xs { font-size: 12px; }
.source-summary :deep(th), .source-summary :deep(td) { padding: 6px 12px !important; }
</style>
