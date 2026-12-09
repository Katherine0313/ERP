<template>
  <a-modal
      :visible="visible"
      :title="orderId ? '修改采购订单' : '新增采购订单'"
      width="1200px"
      :footer="null"
      :mask-closable="false"
      @cancel="close"
  >
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-row :gutter="16">
        <a-col :span="6">
          <a-form-item label="供应商" name="supplierId">
            <a-select v-model:value="form.supplierId" show-search option-filter-prop="label"
                      :options="supplierOptions" placeholder="请选择供应商" />
          </a-form-item>
        </a-col>
        <a-col :span="5">
          <a-form-item label="业务日期" name="bizDate">
            <a-date-picker v-model:value="form.bizDate" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="5">
          <a-form-item label="期望到货日期" name="expectDate">
            <a-date-picker v-model:value="form.expectDate" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="4">
          <a-form-item label="优惠金额" name="discountAmount">
            <a-input-number v-model:value="form.discountAmount" :min="0" :precision="6" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="4">
          <a-form-item label="备注" name="remark">
            <a-input v-model:value="form.remark" :maxlength="500" placeholder="订单备注" />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>

    <PurchaseItemEditor v-model:rows="rows" bill-type="ORDER" :supplier-id="form.supplierId" />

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
  addPurchaseOrder,
  auditPurchaseOrder,
  getPurchaseOrder,
  updatePurchaseOrder,
} from '@/api/purchase/order.js'
import { listSupplier } from '@/api/basic/supplier.js'
import PurchaseItemEditor from './PurchaseItemEditor.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  orderId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const submitMode = ref('draft')
const rows = ref([])
const supplierOptions = ref([])
let rowSeq = 0

const emptyForm = () => ({
  supplierId: undefined,
  bizDate: dayjs(),
  expectDate: null,
  discountAmount: 0,
  remark: '',
})
const form = reactive(emptyForm())

const formRules = {
  supplierId: [{ required: true, message: '请选择供应商', trigger: 'change' }],
  bizDate: [{ required: true, message: '请选择业务日期', trigger: 'change' }],
  remark: [{ max: 500, message: '备注不能超过500个字符', trigger: 'blur' }],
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
  sourceItemId: item.sourceItemId || null,
})

const resetForm = () => {
  Object.assign(form, emptyForm())
  rows.value = []
  formRef.value?.clearValidate()
}

const loadSupplierOptions = () => {
  listSupplier().then(res => {
    supplierOptions.value = (res.data.data || []).map(item => ({
      value: item.id,
      label: `${item.name}${item.supplierNo ? '（' + item.supplierNo + '）' : ''}`,
    }))
  }).catch(err => console.log('供应商下拉加载失败', err))
}

const loadDetail = id => {
  getPurchaseOrder(id).then(res => {
    const detail = res.data.data || {}
    Object.assign(form, {
      supplierId: detail.supplierId,
      bizDate: detail.bizDate ? dayjs(detail.bizDate) : dayjs(),
      expectDate: detail.expectDate ? dayjs(detail.expectDate) : null,
      discountAmount: Number(detail.discountAmount || 0),
      remark: detail.remark || '',
    })
    rows.value = (detail.items || []).map(toRow)
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('采购订单详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  resetForm()
  loadSupplierOptions()
  if (props.orderId) {
    loadDetail(props.orderId)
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
    if (Number(rows.value[i].price) < 0) {
      message.warning(`第 ${i + 1} 行单价不能为负`)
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
      supplierId: form.supplierId,
      bizDate: form.bizDate.format('YYYY-MM-DDTHH:mm:ss'),
      expectDate: form.expectDate ? form.expectDate.format('YYYY-MM-DDTHH:mm:ss') : null,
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
    if (props.orderId) {
      return updatePurchaseOrder(props.orderId, payload)
          .then(() => (auditNow ? auditPurchaseOrder(props.orderId) : null))
    }
    return addPurchaseOrder(payload).then(res => {
      const id = res.data.data
      return auditNow ? auditPurchaseOrder(id) : null
    })
  }).then(result => {
    if (result === null) return
    message.success(submitMode.value === 'audit' ? '保存并审核成功' : '保存成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    console.log('采购订单保存失败', err)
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
