<template>
  <a-modal
      :visible="visible"
      :title="tenantId ? '修改租户' : '新增租户'"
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
          <a-form-item label="租户编码" name="tenantCode">
            <a-input v-model:value="form.tenantCode" :maxlength="64" placeholder="如 T001" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="租户名称" name="tenantName">
            <a-input v-model:value="form.tenantName" :maxlength="128" placeholder="请输入租户名称" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="联系人" name="contactName">
            <a-input v-model:value="form.contactName" :maxlength="64" placeholder="请输入联系人" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="联系电话" name="contactPhone">
            <a-input v-model:value="form.contactPhone" :maxlength="20" placeholder="请输入联系电话" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="用户数上限（0 表示不限）" name="userLimit">
            <a-input-number v-model:value="form.userLimit" :min="0" :precision="0" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="到期时间" name="expireTime">
            <a-date-picker v-model:value="form.expireTime" show-time style="width: 100%"
                           value-format="YYYY-MM-DDTHH:mm:ss" placeholder="请选择到期时间" />
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-form-item label="状态" name="status">
            <a-radio-group v-model:value="form.status">
              <a-radio :value="1">正常</a-radio>
              <a-radio :value="0">停用</a-radio>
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
import { addTenant, pageTenant, updateTenant } from '@/api/system/tenant.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  tenantId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)

const emptyForm = () => ({
  tenantCode: '',
  tenantName: '',
  contactName: '',
  contactPhone: '',
  userLimit: 0,
  expireTime: null,
  status: 1,
  remark: '',
})
const form = reactive(emptyForm())

const formRules = {
  tenantCode: [{ required: true, whitespace: true, message: '请输入租户编码', trigger: 'blur' }],
  tenantName: [{ required: true, whitespace: true, message: '请输入租户名称', trigger: 'blur' }],
  remark: [{ max: 500, message: '备注不能超过500个字符', trigger: 'blur' }],
}

const loadDetail = id => {
  // 租户没有单独详情接口，从分页结果里取
  pageTenant({ pageNum: 1, pageSize: 100 }).then(res => {
    const detail = (res.data.data.records || []).find(item => item.id === id)
    if (!detail) return
    Object.assign(form, {
      tenantCode: detail.tenantCode || '',
      tenantName: detail.tenantName || '',
      contactName: detail.contactName || '',
      contactPhone: detail.contactPhone || '',
      userLimit: detail.userLimit ?? 0,
      expireTime: detail.expireTime || null,
      status: detail.status ?? 1,
      remark: detail.remark || '',
    })
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('租户详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  Object.assign(form, emptyForm())
  formRef.value?.clearValidate()
  if (props.tenantId) {
    loadDetail(props.tenantId)
  }
})

const close = () => {
  emit('update:visible', false)
}

const onSubmit = () => {
  formRef.value.validate().then(() => {
    submitting.value = true
    const payload = {
      tenantCode: form.tenantCode.trim(),
      tenantName: form.tenantName.trim(),
      contactName: form.contactName || null,
      contactPhone: form.contactPhone || null,
      userLimit: form.userLimit,
      expireTime: form.expireTime || null,
      status: form.status,
      remark: form.remark || null,
    }
    return props.tenantId ? updateTenant(props.tenantId, payload) : addTenant(payload)
  }).then(() => {
    message.success(props.tenantId ? '修改成功' : '新增成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    console.log('租户保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}
</script>
