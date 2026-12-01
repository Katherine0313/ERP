<script setup>
import { reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { addSaler, getSaler, updateSaler } from '@/api/basic/saler.js'

const props = defineProps({
    visible: { type: Boolean, default: false },
    salerId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)

function emptyForm() {
    return {
        name: '',
        mobile: '',
        email: '',
        enabled: true,
        sort: 0,
        remark: '',
    }
}

const form = reactive(emptyForm())

const formRules = {
    name: [
        { required: true, message: '请输入销售员姓名', trigger: 'blur' },
        { max: 50, message: '销售员姓名不能超过50个字符', trigger: 'blur' },
    ],
    mobile: [{ max: 30, message: '手机号不能超过30个字符', trigger: 'blur' }],
    email: [
        { type: 'email', message: '电子邮箱格式不正确', trigger: 'blur' },
        { max: 100, message: '邮箱不能超过100个字符', trigger: 'blur' },
    ],
    remark: [{ max: 500, message: '备注不能超过500个字符', trigger: 'blur' }],
}

function resetForm() {
    Object.assign(form, emptyForm())
    formRef.value?.clearValidate()
}

async function loadDetail(id) {
    const res = await getSaler(id)
    const data = res.data.data
    Object.assign(form, {
        name: data.name || '',
        mobile: data.mobile || '',
        email: data.email || '',
        enabled: data.enabled !== false,
        sort: data.sort ?? 0,
        remark: data.remark || '',
    })
    formRef.value?.clearValidate()
}

watch(() => props.visible, visible => {
    if (!visible) {
        return
    }
    resetForm()
    if (props.salerId) {
        loadDetail(props.salerId)
    }
})

function close() {
    emit('update:visible', false)
}

async function onSubmit() {
    try {
        await formRef.value.validate()
    } catch (error) {
        return
    }
    const payload = {
        name: (form.name || '').trim(),
        mobile: form.mobile,
        email: form.email,
        enabled: form.enabled,
        sort: form.sort ?? 0,
        remark: form.remark,
    }
    submitting.value = true
    try {
        if (props.salerId) {
            await updateSaler(props.salerId, payload)
            message.success('修改成功')
        } else {
            await addSaler(payload)
            message.success('新增成功')
        }
        emit('saved')
        close()
    } finally {
        submitting.value = false
    }
}
</script>

<template>
  <a-modal
      :visible="visible"
      :title="salerId ? '修改销售员' : '新增销售员'"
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
          <a-form-item label="销售员姓名" name="name">
            <a-input v-model:value="form.name" :maxlength="50" placeholder="请输入姓名" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="排序" name="sort">
            <a-input-number v-model:value="form.sort" :precision="0" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="手机号" name="mobile">
            <a-input v-model:value="form.mobile" :maxlength="30" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="电子邮箱" name="email">
            <a-input v-model:value="form.email" :maxlength="100" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="状态" name="enabled">
            <a-switch v-model:checked="form.enabled" checked-children="启用" un-checked-children="停用" />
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
