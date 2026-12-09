<template>
  <a-modal
      :visible="visible"
      :title="supplierId ? '修改供应商' : '新增供应商'"
      width="760px"
      :confirm-loading="submitting"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-row :gutter="16">
        <a-col :span="12">
          <a-form-item label="供应商名称" name="name">
            <a-input v-model:value="form.name" :maxlength="100" placeholder="请输入供应商名称" />
          </a-form-item>
        </a-col>
        <a-col :span="6">
          <a-form-item label="供应商类型" name="supplierType">
            <a-select v-model:value="form.supplierType" :options="supplierTypeOptions" />
          </a-form-item>
        </a-col>
        <a-col :span="6">
          <a-form-item label="供应商分类" name="supplierCategory">
            <a-select v-model:value="form.supplierCategory" :options="supplierCategoryOptions" />
          </a-form-item>
        </a-col>

        <a-col :span="8">
          <a-form-item label="联系人" name="contacts">
            <a-input v-model:value="form.contacts" :maxlength="50" placeholder="请输入联系人" />
          </a-form-item>
        </a-col>
        <a-col :span="8">
          <a-form-item label="手机号码" name="mobile">
            <a-input v-model:value="form.mobile" :maxlength="30" placeholder="请输入手机号码" />
          </a-form-item>
        </a-col>
        <a-col :span="8">
          <a-form-item label="联系电话" name="phone">
            <a-input v-model:value="form.phone" :maxlength="30" placeholder="请输入座机号码" />
          </a-form-item>
        </a-col>

        <a-col :span="8">
          <a-form-item label="电子邮箱" name="email">
            <a-input v-model:value="form.email" :maxlength="100" placeholder="请输入电子邮箱" />
          </a-form-item>
        </a-col>
        <a-col :span="8">
          <a-form-item label="传真" name="fax">
            <a-input v-model:value="form.fax" :maxlength="30" placeholder="请输入传真" />
          </a-form-item>
        </a-col>
        <a-col :span="8">
          <a-form-item label="税率(%)" name="taxRate">
            <a-input-number v-model:value="form.taxRate" :min="0" :max="100" :precision="4" style="width: 100%" />
          </a-form-item>
        </a-col>

        <a-col :span="12">
          <a-form-item label="纳税人识别号" name="taxNum">
            <a-input v-model:value="form.taxNum" :maxlength="18" placeholder="18 位统一社会信用代码" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="期初应付" name="beginNeedPay">
            <a-input-number v-model:value="form.beginNeedPay" :min="0" :precision="6"
                            :disabled="!!supplierId" style="width: 100%" />
            <div v-if="supplierId" class="field-help">期初应付仅在新建时填写</div>
          </a-form-item>
        </a-col>

        <a-col :span="12">
          <a-form-item label="开户行" name="bankName">
            <a-input v-model:value="form.bankName" :maxlength="100" placeholder="请输入开户行" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="银行账号" name="accountNumber">
            <a-input v-model:value="form.accountNumber" :maxlength="50" placeholder="请输入银行账号" />
          </a-form-item>
        </a-col>

        <a-col :span="18">
          <a-form-item label="地址" name="address">
            <a-input v-model:value="form.address" :maxlength="255" placeholder="请输入地址" />
          </a-form-item>
        </a-col>
        <a-col :span="6">
          <a-form-item label="邮政编码" name="postCode">
            <a-input v-model:value="form.postCode" :maxlength="10" placeholder="邮政编码" />
          </a-form-item>
        </a-col>

        <a-col :span="24">
          <a-form-item label="状态" name="enabled">
            <a-radio-group v-model:value="form.enabled">
              <a-radio :value="true">启用</a-radio>
              <a-radio :value="false">停用</a-radio>
            </a-radio-group>
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-form-item label="备注" name="remark">
            <a-textarea v-model:value="form.remark" :rows="3" :maxlength="500" show-count />
          </a-form-item>
        </a-col>
      </a-row>
    </a-form>
  </a-modal>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { addSupplier, getSupplier, updateSupplier } from '@/api/basic/supplier.js'
import { SUPPLIER_CATEGORY, SUPPLIER_TYPE } from '@/utils/dict.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  supplierId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const supplierTypeOptions = SUPPLIER_TYPE.map(item => ({ value: item.value, label: item.label }))
const supplierCategoryOptions = SUPPLIER_CATEGORY.map(item => ({ value: item.value, label: item.label }))

const emptyForm = () => ({
  name: '',
  supplierType: '1',
  supplierCategory: 'GOODS',
  contacts: '',
  mobile: '',
  phone: '',
  fax: '',
  email: '',
  taxNum: '',
  taxRate: 13,
  bankName: '',
  accountNumber: '',
  address: '',
  postCode: '',
  beginNeedPay: 0,
  enabled: true,
  remark: '',
})
const form = reactive(emptyForm())

const formRules = {
  name: [
    { required: true, whitespace: true, message: '请输入供应商名称', trigger: 'blur' },
    { max: 100, message: '供应商名称不能超过100个字符', trigger: 'blur' },
  ],
  supplierType: [{ required: true, message: '请选择供应商类型', trigger: 'change' }],
  supplierCategory: [{ required: true, message: '请选择供应商分类', trigger: 'change' }],
  remark: [{ max: 500, message: '备注不能超过500个字符', trigger: 'blur' }],
}

const resetForm = () => {
  Object.assign(form, emptyForm())
  formRef.value?.clearValidate()
}

const loadDetail = id => {
  getSupplier(id).then(res => {
    const detail = res.data.data
    Object.assign(form, {
      name: detail.name || '',
      supplierType: detail.supplierType || '1',
      supplierCategory: detail.supplierCategory || 'GOODS',
      contacts: detail.contacts || '',
      mobile: detail.mobile || '',
      phone: detail.phone || '',
      fax: detail.fax || '',
      email: detail.email || '',
      taxNum: detail.taxNum || '',
      taxRate: detail.taxRate ?? 0,
      bankName: detail.bankName || '',
      accountNumber: detail.accountNumber || '',
      address: detail.address || '',
      postCode: detail.postCode || '',
      beginNeedPay: detail.beginNeedPay ?? 0,
      enabled: detail.enabled !== false,
      remark: detail.remark || '',
    })
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('供应商详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  resetForm()
  if (props.supplierId) {
    loadDetail(props.supplierId)
  }
})

const close = () => {
  emit('update:visible', false)
}

const onSubmit = () => {
  formRef.value.validate().then(() => {
    submitting.value = true
    const payload = {
      name: form.name.trim(),
      supplierType: form.supplierType,
      supplierCategory: form.supplierCategory,
      contacts: form.contacts || null,
      mobile: form.mobile || null,
      phone: form.phone || null,
      fax: form.fax || null,
      email: form.email || null,
      taxNum: form.taxNum || null,
      taxRate: form.taxRate,
      bankName: form.bankName || null,
      accountNumber: form.accountNumber || null,
      address: form.address || null,
      postCode: form.postCode || null,
      enabled: form.enabled,
      remark: form.remark || null,
    }
    if (!props.supplierId) {
      payload.beginNeedPay = form.beginNeedPay
    }
    return props.supplierId
        ? updateSupplier(props.supplierId, payload)
        : addSupplier(payload)
  }).then(() => {
    message.success(props.supplierId ? '修改成功' : '新增成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    console.log('供应商保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}
</script>

<style scoped>
.field-help {
  margin-top: 4px;
  color: #999;
  font-size: 12px;
}
</style>
