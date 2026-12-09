<template>
  <a-modal
      :visible="visible"
      :title="returnId ? '修改采购退货单' : '新增采购退货单'"
      width="1200px"
      :footer="null"
      :mask-closable="false"
      @cancel="close"
  >
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-row :gutter="16">
        <a-col :span="6">
          <a-form-item label="来源采购入库单">
            <a-select v-model:value="form.inId" show-search option-filter-prop="label" allow-clear
                      :options="inOptions" placeholder="可空，手工退货" @change="onInChange" />
          </a-form-item>
        </a-col>
        <a-col :span="5">
          <a-form-item label="供应商" name="supplierId">
            <a-select v-model:value="form.supplierId" show-search option-filter-prop="label"
                      :options="supplierOptions" placeholder="请选择供应商" :disabled="!!form.inId" />
          </a-form-item>
        </a-col>
        <a-col :span="5">
          <a-form-item label="出库仓" name="depotId">
            <a-select v-model:value="form.depotId" :options="depotOptions" placeholder="请选择仓库"
                      show-search option-filter-prop="label" :disabled="!!form.inId" />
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

    <PurchaseItemEditor v-model:rows="rows" bill-type="RETURN" :supplier-id="form.supplierId" />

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
  addPurchaseReturn,
  auditPurchaseReturn,
  getPurchaseReturn,
  updatePurchaseReturn,
} from '@/api/purchase/purchaseReturn.js'
import { getPurchaseIn, listInAvailableItems, pagePurchaseIn } from '@/api/purchase/purchaseIn.js'
import { listSupplier } from '@/api/basic/supplier.js'
import { listDepotOptions } from '@/api/warehouse/bill.js'
import PurchaseItemEditor from './PurchaseItemEditor.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  returnId: { type: [Number, String], default: null },
  initialInId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const submitMode = ref('draft')
const rows = ref([])
const supplierOptions = ref([])
const depotOptions = ref([])
const inOptions = ref([])
let rowSeq = 0

const emptyForm = () => ({
  inId: undefined,
  supplierId: undefined,
  depotId: undefined,
  bizDate: dayjs(),
  discountAmount: 0,
  remark: '',
})
const form = reactive(emptyForm())

const formRules = {
  depotId: [{ required: true, message: '请选择出库仓', trigger: 'change' }],
  bizDate: [{ required: true, message: '请选择业务日期', trigger: 'change' }],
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
  sourceItemId: item.inItemId || item.sourceItemId || null,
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
  pagePurchaseIn({ status: '1', pageNum: 1, pageSize: 100 }).then(res => {
    inOptions.value = (res.data.data.records || []).map(item => ({
      value: item.id,
      label: `${item.inNo}（${item.supplierName || '-'}）`,
    }))
  }).catch(err => console.log('已审核入库单加载失败', err))
}

const onInChange = inId => {
  if (!inId) {
    rows.value = []
    form.supplierId = undefined
    return
  }
  getPurchaseIn(inId).then(res => {
    const detail = res.data.data || {}
    form.supplierId = detail.supplierId
    form.depotId = detail.depotId
    return listInAvailableItems(inId)
  }).then(res => {
    const list = res.data.data || []
    rows.value = list.map(item => toRow({
      ...item,
      qty: item.remainingQty,
      inItemId: item.id,
    }))
    if (rows.value.length === 0) {
      message.warning('该入库单没有可退数量')
    }
  }).catch(err => {
    console.log('可退明细加载失败', err)
  })
}

const loadDetail = id => {
  getPurchaseReturn(id).then(res => {
    const detail = res.data.data || {}
    Object.assign(form, {
      inId: detail.inId || undefined,
      supplierId: detail.supplierId || undefined,
      depotId: detail.depotId || undefined,
      bizDate: detail.bizDate ? dayjs(detail.bizDate) : dayjs(),
      discountAmount: Number(detail.discountAmount || 0),
      remark: detail.remark || '',
    })
    rows.value = (detail.items || []).map(toRow)
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('采购退货单详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  resetForm()
  loadOptions()
  if (props.returnId) {
    loadDetail(props.returnId)
  } else if (props.initialInId) {
    form.inId = Number(props.initialInId)
    onInChange(form.inId)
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
      inId: form.inId || null,
      supplierId: form.inId ? null : form.supplierId,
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
    if (props.returnId) {
      return updatePurchaseReturn(props.returnId, payload)
          .then(() => (auditNow ? auditPurchaseReturn(props.returnId) : null))
    }
    return addPurchaseReturn(payload).then(res => {
      const id = res.data.data
      return auditNow ? auditPurchaseReturn(id) : null
    })
  }).then(result => {
    if (result === null) return
    message.success(submitMode.value === 'audit' ? '保存并审核成功' : '保存成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    console.log('采购退货单保存失败', err)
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
