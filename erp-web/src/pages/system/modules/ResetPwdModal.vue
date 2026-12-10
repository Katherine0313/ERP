<template>
  <a-modal
      :visible="visible"
      :title="`重置密码${user ? ' - ' + user.username : ''}`"
      width="420px"
      :confirm-loading="submitting"
      ok-text="确定"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-form-item label="新密码" name="password">
        <a-input-password v-model:value="form.password" :maxlength="20" placeholder="6-20 位" />
      </a-form-item>
      <a-form-item label="确认新密码" name="confirmPassword">
        <a-input-password v-model:value="form.confirmPassword" :maxlength="20" placeholder="请再次输入新密码" />
      </a-form-item>
    </a-form>
  </a-modal>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { resetUserPassword } from '@/api/system/user.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  user: { type: Object, default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const form = reactive({ password: '', confirmPassword: '' })

const validateConfirm = async (rule, value) => {
  if (!value) {
    throw new Error('请再次输入新密码')
  }
  if (value !== form.password) {
    throw new Error('两次输入的密码不一致')
  }
}

const formRules = {
  password: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需为 6-20 位', trigger: 'blur' },
  ],
  confirmPassword: [{ validator: validateConfirm, trigger: 'blur' }],
}

watch(() => props.visible, visible => {
  if (!visible) return
  form.password = ''
  form.confirmPassword = ''
  formRef.value?.clearValidate()
})

const close = () => {
  emit('update:visible', false)
}

const onSubmit = () => {
  formRef.value.validate().then(() => {
    submitting.value = true
    return resetUserPassword(props.user.id, form.password)
  }).then(() => {
    message.success('密码已重置')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    console.log('重置密码失败', err)
  }).finally(() => {
    submitting.value = false
  })
}
</script>
