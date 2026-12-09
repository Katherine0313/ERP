<template>
  <a-modal
      :visible="visible"
      :title="requisitionId ? '修改请购单' : '新增请购单'"
      width="1200px"
      :confirm-loading="submitting"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-row :gutter="16">
        <a-col :span="6">
          <a-form-item label="需求部门" name="deptName">
            <a-input v-model:value="form.deptName" :maxlength="64" placeholder="请输入需求部门" />
          </a-form-item>
        </a-col>
        <a-col :span="6">
          <a-form-item label="申请人" name="applyName">
            <a-input v-model:value="form.applyName" :maxlength="50" placeholder="请输入申请人" />
          </a-form-item>
        </a-col>
        <a-col :span="6">
          <a-form-item label="业务日期" name="bizDate">
            <a-date-picker v-model:value="form.bizDate" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="6">
          <a-form-item label="期望到货日期" name="expectDate">
            <a-date-picker v-model:value="form.expectDate" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-form-item label="备注" name="remark">
            <a-input v-model:value="form.remark" :maxlength="500" placeholder="请购说明" />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>

    <PurchaseItemEditor v-model:rows="rows" bill-type="REQUISITION" />
  </a-modal>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { message } from 'ant-design-vue'
import { addRequisition, getRequisition, updateRequisition } from '@/api/purchase/requisition.js'
import PurchaseItemEditor from './PurchaseItemEditor.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  requisitionId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const rows = ref([])
let rowSeq = 0

const emptyForm = () => ({
  deptName: '',
  applyName: '',
  bizDate: dayjs(),
  expectDate: null,
  remark: '',
})
const form = reactive(emptyForm())

const formRules = {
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
  price: Number(item.suggestPrice ?? item.price ?? 0),
  taxRate: 0,
  includeTax: '0',
  remark: item.remark || '',
})

const resetForm = () => {
  Object.assign(form, emptyForm())
  rows.value = []
  formRef.value?.clearValidate()
}

const loadDetail = id => {
  getRequisition(id).then(res => {
    const detail = res.data.data || {}
    Object.assign(form, {
      deptName: detail.deptName || '',
      applyName: detail.applyName || '',
      bizDate: detail.bizDate ? dayjs(detail.bizDate) : dayjs(),
      expectDate: detail.expectDate ? dayjs(detail.expectDate) : null,
      remark: detail.remark || '',
    })
    rows.value = (detail.items || []).map(toRow)
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('请购单详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  resetForm()
  if (props.requisitionId) {
    loadDetail(props.requisitionId)
  }
})

const close = () => emit('update:visible', false)

const onSubmit = () => {
  formRef.value.validate().then(() => {
    if (rows.value.length === 0) {
      message.warning('请至少添加一件商品')
      return Promise.reject(new Error('empty'))
    }
    for (let i = 0; i < rows.value.length; i++) {
      if (!(Number(rows.value[i].qty) > 0)) {
        message.warning(`第 ${i + 1} 行数量必须大于 0`)
        return Promise.reject(new Error('qty'))
      }
    }
    submitting.value = true
    const payload = {
      deptName: form.deptName || null,
      applyName: form.applyName || null,
      bizDate: form.bizDate.format('YYYY-MM-DDTHH:mm:ss'),
      expectDate: form.expectDate ? form.expectDate.format('YYYY-MM-DDTHH:mm:ss') : null,
      remark: form.remark || null,
      clientRequestId: `${Date.now()}-${Math.random().toString(16).slice(2)}`,
      items: rows.value.map(row => ({
        skuId: row.skuId,
        unitId: row.unitId,
        qty: Number(row.qty),
        price: Number(row.price || 0),
        remark: row.remark || null,
      })),
    }
    return props.requisitionId
        ? updateRequisition(props.requisitionId, payload)
        : addRequisition(payload)
  }).then(() => {
    message.success(props.requisitionId ? '修改成功' : '新增成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && (err.errorFields || err.message === 'empty' || err.message === 'qty')) return
    console.log('请购单保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}
</script>
