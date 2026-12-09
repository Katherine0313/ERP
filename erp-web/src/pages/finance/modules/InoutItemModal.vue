<template>
  <a-modal
      :visible="visible"
      :title="itemId ? '修改收支类别' : '新增收支类别'"
      width="560px"
      :confirm-loading="submitting"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-row :gutter="16">
        <a-col :span="24">
          <a-form-item label="类别名称" name="name">
            <a-input v-model:value="form.name" :maxlength="64" placeholder="请输入类别名称" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="收支方向" name="direction">
            <a-radio-group v-model:value="form.direction" :options="directionOptions" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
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
import { reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import {
  addFinanceInoutItem,
  getFinanceInoutItem,
  updateFinanceInoutItem,
} from '@/api/finance/inout-item.js'
import { FINANCE_DIRECTION } from '@/utils/dict.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  itemId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const emptyForm = () => ({
  name: '',
  direction: 'IN',
  status: '1',
  remark: '',
})
const form = reactive(emptyForm())

const directionOptions = Object.keys(FINANCE_DIRECTION).map(value => ({
  value,
  label: FINANCE_DIRECTION[value].text,
}))
const statusOptions = [
  { value: '1', label: '启用' },
  { value: '0', label: '停用' },
]
const formRules = {
  name: [
    { required: true, whitespace: true, message: '请输入类别名称', trigger: 'blur' },
    { max: 64, message: '类别名称不能超过64个字符', trigger: 'blur' },
  ],
  direction: [{ required: true, message: '请选择收支方向', trigger: 'change' }],
  remark: [{ max: 500, message: '备注不能超过500个字符', trigger: 'blur' }],
}

const resetForm = () => {
  Object.assign(form, emptyForm())
  formRef.value?.clearValidate()
}

const loadDetail = id => {
  getFinanceInoutItem(id).then(res => {
    const detail = res.data.data
    Object.assign(form, {
      name: detail.name || '',
      direction: detail.direction || 'IN',
      status: detail.status ?? '1',
      remark: detail.remark || '',
    })
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('收支类别详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  resetForm()
  if (props.itemId) {
    loadDetail(props.itemId)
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
      direction: form.direction,
      status: form.status,
      remark: form.remark,
    }
    return props.itemId
        ? updateFinanceInoutItem(props.itemId, payload)
        : addFinanceInoutItem(payload)
  }).then(() => {
    message.success(props.itemId ? '修改成功' : '新增成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    console.log('收支类别保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}
</script>
