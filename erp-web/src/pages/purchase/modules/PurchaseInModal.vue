<template>
  <a-modal
      :visible="visible"
      :title="inId ? '修改采购入库单' : '新增采购入库单'"
      width="1200px"
      :footer="null"
      :mask-closable="false"
      @cancel="close"
  >
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-row :gutter="16">
        <a-col :span="6">
          <a-form-item label="来源采购订单">
            <a-select v-model:value="form.orderId" show-search option-filter-prop="label" allow-clear
                      :options="orderOptions" placeholder="可空，手工入库" @change="onOrderChange" />
          </a-form-item>
        </a-col>
        <a-col :span="5">
          <a-form-item label="供应商" name="supplierId">
            <a-select v-model:value="form.supplierId" show-search option-filter-prop="label"
                      :options="supplierOptions" placeholder="请选择供应商" :disabled="!!form.orderId" />
          </a-form-item>
        </a-col>
        <a-col :span="5">
          <a-form-item label="入库仓" name="depotId">
            <a-select v-model:value="form.depotId" :options="depotOptions" placeholder="请选择仓库"
                      show-search option-filter-prop="label" />
          </a-form-item>
        </a-col>
        <a-col :span="4">
          <a-form-item label="业务日期" name="bizDate">
            <a-date-picker v-model:value="form.bizDate" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="2">
          <a-form-item label="优惠金额">
            <a-input-number v-model:value="form.discountAmount" :min="0" :precision="6" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="2">
          <a-form-item label="备注">
            <a-input v-model:value="form.remark" :maxlength="500" placeholder="备注" />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>

    <PurchaseItemEditor v-model:rows="rows" bill-type="IN" :supplier-id="form.supplierId" />

    <div class="footer-actions">
      <a-space>
        <a-button @click="close">取消</a-button>
        <a-button :loading="submitting && submitMode === 'draft'" :disabled="submitting" @click="onSubmit(false)">
          保存草稿
        </a-button>
        <a-button type="primary" :loading="submitting && submitMode === 'audit'" :disabled="submitting"
                  @click="onSubmit(true)">
          保存并审核
        </a-button>
      </a-space>
    </div>
  </a-modal>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { message } from 'ant-design-vue'
import {
  addPurchaseIn,
  auditPurchaseIn,
  getPurchaseIn,
  updatePurchaseIn,
} from '@/api/purchase/purchaseIn.js'
import { getPurchaseOrder, listOpenPurchaseOrder, listOrderAvailableItems } from '@/api/purchase/order.js'
import { listSupplier } from '@/api/basic/supplier.js'
import { listDepotOptions } from '@/api/warehouse/bill.js'
import PurchaseItemEditor from './PurchaseItemEditor.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  inId: { type: [Number, String], default: null },
  initialOrderId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const submitMode = ref('draft')
const rows = ref([])
const supplierOptions = ref([])
const depotOptions = ref([])
const orderOptions = ref([])
let rowSeq = 0

const emptyForm = () => ({
  orderId: undefined,
  supplierId: undefined,
  depotId: undefined,
  bizDate: dayjs(),
  discountAmount: 0,
  remark: '',
})
const form = reactive(emptyForm())

const formRules = {
  depotId: [{ required: true, message: '请选择入库仓', trigger: 'change' }],
  bizDate: [{ required: true, message: '请选择业务日期', trigger: 'change' }],
  supplierId: [{
    validator: () => (form.orderId || form.supplierId)
        ? Promise.resolve() : Promise.reject('请选择供应商'),
    trigger: 'change',
  }],
}

const nextKey = () => {
  rowSeq += 1
  return `row_${rowSeq}`
}

const toRow = item => ({
  key: nextKey(),
  skuId: item.skuId,
  productId: item.productId,
  productName: item.productName,
  skuCode: item.skuCode,
  specText: item.specText,
  units: [{ unitId: item.unitId, unitName: item.unitName, ratio: Number(item.ratio || 1) }],
  unitId: item.unitId,
  unitName: item.unitName,
  ratio: Number(item.ratio || 1),
  qty: Number(item.qty || 0),
  price: Number(item.price || 0),
  taxRate: Number(item.taxRate || 0),
  includeTax: item.includeTax || '0',
  remark: item.remark || '',
  sourceItemId: item.orderItemId || item.sourceItemId || null,
})

const resetForm = () => {
  Object.assign(form, emptyForm())
  rows.value = []
  formRef.value?.clearValidate()
}

const loadOptions = () => {
  listSupplier().then(res => {
    supplierOptions.value = (res.data.data || []).map(item => ({ value: item.id, label: item.name }))
  }).catch(err => console.log('供应商下拉加载失败', err))
  listDepotOptions({ enabled: true }).then(res => {
    const list = res.data.data || []
    depotOptions.value = list.map(item => ({ value: item.id, label: item.depotName }))
    if (!form.depotId && list.length > 0) {
      const defaultDepot = list.find(item => item.isDefault) || list[0]
      form.depotId = defaultDepot.id
    }
  }).catch(err => console.log('仓库下拉加载失败', err))
  listOpenPurchaseOrder().then(res => {
    orderOptions.value = (res.data.data || []).map(item => ({
      value: item.id,
      label: `${item.orderNo}（${item.supplierName || '-'}）`,
    }))
  }).catch(err => console.log('可入库订单加载失败', err))
}

const onOrderChange = orderId => {
  if (!orderId) {
    rows.value = []
    form.supplierId = undefined
    return
  }
  getPurchaseOrder(orderId).then(res => {
    const order = res.data.data || {}
    form.supplierId = order.supplierId
    return listOrderAvailableItems(orderId)
  }).then(res => {
    const list = res.data.data || []
    rows.value = list.map(item => toRow({
      ...item,
      qty: item.remainingQty,
      orderItemId: item.id,
    }))
    if (rows.value.length === 0) {
      message.warning('该订单没有剩余可入库数量')
    }
  }).catch(err => {
    console.log('订单可入库明细加载失败', err)
  })
}

const loadDetail = id => {
  getPurchaseIn(id).then(res => {
    const detail = res.data.data || {}
    Object.assign(form, {
      orderId: detail.orderId || undefined,
      supplierId: detail.supplierId || undefined,
      depotId: detail.depotId || undefined,
      bizDate: detail.bizDate ? dayjs(detail.bizDate) : dayjs(),
      discountAmount: Number(detail.discountAmount || 0),
      remark: detail.remark || '',
    })
    rows.value = (detail.items || []).map(toRow)
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('采购入库单详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  resetForm()
  loadOptions()
  if (props.inId) {
    loadDetail(props.inId)
  } else if (props.initialOrderId) {
    form.orderId = Number(props.initialOrderId)
    onOrderChange(form.orderId)
  }
})

const close = () => emit('update:visible', false)

const validateRows = () => {
  if (rows.value.length === 0) {
    message.warning('请至少添加一件商品')
    return false
  }
  for (let i = 0; i < rows.value.length; i++) {
    if (!(Number(rows.value[i].qty) > 0)) {
      message.warning(`第 ${i + 1} 行数量必须大于 0`)
      return false
    }
  }
  return true
}

const onSubmit = auditNow => {
  formRef.value.validate().then(() => {
    if (!validateRows()) return null
    submitMode.value = auditNow ? 'audit' : 'draft'
    submitting.value = true
    const payload = {
      orderId: form.orderId || null,
      supplierId: form.orderId ? null : form.supplierId,
      depotId: form.depotId,
      bizDate: form.bizDate.format('YYYY-MM-DDTHH:mm:ss'),
      discountAmount: Number(form.discountAmount || 0),
      remark: form.remark || null,
      clientRequestId: `${Date.now()}-${Math.random().toString(16).slice(2)}`,
      items: rows.value.map(row => ({
        skuId: row.skuId,
        unitId: row.unitId,
        qty: Number(row.qty),
        price: Number(row.price || 0),
        taxRate: Number(row.taxRate || 0),
        includeTax: row.includeTax || '0',
        sourceItemId: row.sourceItemId || null,
        remark: row.remark || null,
      })),
    }
    if (props.inId) {
      return updatePurchaseIn(props.inId, payload)
          .then(() => (auditNow ? auditPurchaseIn(props.inId) : null))
    }
    return addPurchaseIn(payload).then(res => {
      const id = res.data.data
      return auditNow ? auditPurchaseIn(id) : null
    })
  }).then(result => {
    if (result === null) return
    message.success(submitMode.value === 'audit' ? '保存并审核成功' : '保存成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    if (err && typeof err === 'string') {
      message.warning(err)
      return
    }
    console.log('采购入库单保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}
</script>

<style scoped>
.footer-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
