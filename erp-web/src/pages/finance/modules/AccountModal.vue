<template>
  <a-modal
      :visible="visible"
      :title="accountId ? '修改账户' : '新增账户'"
      width="640px"
      :confirm-loading="submitting"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-row :gutter="16">
        <a-col :span="12">
          <a-form-item label="账户名称" name="accountName">
            <a-input v-model:value="form.accountName" :maxlength="64" placeholder="请输入账户名称" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="账户类型" name="accountType">
            <a-select v-model:value="form.accountType" placeholder="请选择账户类型"
                      :options="accountTypeOptions" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="期初余额" name="openingAmount">
            <a-input-number v-model:value="form.openingAmount" :min="0" :precision="2"
                            :disabled="!openingEditable" placeholder="请输入期初余额" style="width: 100%" />
            <div v-if="!openingEditable" class="field-help">该账户已有资金流水，期初余额不可修改</div>
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="当前余额">
            <a-input-number v-model:value="form.balance" :precision="2" disabled style="width: 100%" />
            <div class="field-help">当前余额由资金流水自动计算</div>
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-form-item label="状态" name="status">
            <a-radio-group v-model:value="form.status" :options="statusOptions" />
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
import { computed, reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { addFinanceAccount, getFinanceAccount, updateFinanceAccount } from '@/api/finance/account.js'
import { FINANCE_ACCOUNT_TYPE } from '@/utils/dict.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  accountId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const emptyForm = () => ({
  accountName: '',
  accountType: undefined,
  openingAmount: 0,
  balance: 0,
  status: '1',
  latestFlowTime: null,
  remark: '',
})
const form = reactive(emptyForm())
const openingEditable = computed(() => !props.accountId || !form.latestFlowTime)

const accountTypeOptions = FINANCE_ACCOUNT_TYPE.map(item => ({ value: item.value, label: item.label }))
const statusOptions = [
  { value: '1', label: '启用' },
  { value: '0', label: '停用' },
]
const formRules = {
  accountName: [
    { required: true, whitespace: true, message: '请输入账户名称', trigger: 'blur' },
    { max: 64, message: '账户名称不能超过64个字符', trigger: 'blur' },
  ],
  accountType: [{ required: true, message: '请选择账户类型', trigger: 'change' }],
  openingAmount: [{ required: true, message: '请输入期初余额', trigger: 'change' }],
  remark: [{ max: 500, message: '备注不能超过500个字符', trigger: 'blur' }],
}

const resetForm = () => {
  Object.assign(form, emptyForm())
  formRef.value?.clearValidate()
}

const loadDetail = id => {
  getFinanceAccount(id).then(res => {
    const detail = res.data.data
    Object.assign(form, {
      accountName: detail.accountName || '',
      accountType: detail.accountType,
      openingAmount: detail.openingAmount ?? 0,
      balance: detail.balance ?? 0,
      status: detail.status ?? '1',
      latestFlowTime: detail.latestFlowTime || null,
      remark: detail.remark || '',
    })
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('财务账户详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  resetForm()
  if (props.accountId) {
    loadDetail(props.accountId)
  }
})

const close = () => {
  emit('update:visible', false)
}

const onSubmit = () => {
  formRef.value.validate().then(() => {
    submitting.value = true
    const payload = {
      accountName: form.accountName.trim(),
      accountType: form.accountType,
      status: form.status,
      remark: form.remark,
    }
    if (openingEditable.value) {
      payload.openingAmount = form.openingAmount
    }
    return props.accountId
        ? updateFinanceAccount(props.accountId, payload)
        : addFinanceAccount(payload)
  }).then(() => {
    message.success(props.accountId ? '修改成功' : '新增成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    console.log('财务账户保存失败', err)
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
