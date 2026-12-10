<template>
  <a-modal
      :visible="visible"
      :title="dataId ? '修改字典项' : '新增字典项'"
      width="560px"
      :confirm-loading="submitting"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-row :gutter="16">
        <a-col :span="12">
          <a-form-item label="字典类型" name="dictType">
            <a-input v-model:value="form.dictType" disabled />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="显示文本" name="dictLabel">
            <a-input v-model:value="form.dictLabel" :maxlength="128" placeholder="请输入显示文本" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="实际值" name="dictValue">
            <a-input v-model:value="form.dictValue" :maxlength="64" placeholder="请输入实际值" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="排序" name="dictSort">
            <a-input-number v-model:value="form.dictSort" :min="0" :precision="0" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="回显色" name="listClass">
            <a-input v-model:value="form.listClass" :maxlength="32" placeholder="如 blue / green" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="是否默认" name="isDefault">
            <a-radio-group v-model:value="form.isDefault">
              <a-radio :value="1">是</a-radio>
              <a-radio :value="0">否</a-radio>
            </a-radio-group>
          </a-form-item>
        </a-col>
        <a-col :span="12">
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
import { addDictData, listDictData, updateDictData } from '@/api/system/dict.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  dictType: { type: String, default: '' },
  dataId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const form = reactive({
  dictType: '',
  dictLabel: '',
  dictValue: '',
  dictSort: 0,
  listClass: '',
  isDefault: 0,
  status: 1,
  remark: '',
})

const formRules = {
  dictLabel: [{ required: true, whitespace: true, message: '请输入显示文本', trigger: 'blur' }],
  dictValue: [{ required: true, whitespace: true, message: '请输入实际值', trigger: 'blur' }],
  remark: [{ max: 500, message: '备注不能超过500个字符', trigger: 'blur' }],
}

const loadDetail = id => {
  listDictData(props.dictType).then(res => {
    const detail = (res.data.data || []).find(item => item.id === id)
    if (!detail) return
    Object.assign(form, {
      dictType: detail.dictType || props.dictType,
      dictLabel: detail.dictLabel || '',
      dictValue: detail.dictValue || '',
      dictSort: detail.dictSort ?? 0,
      listClass: detail.listClass || '',
      isDefault: detail.isDefault ?? 0,
      status: detail.status ?? 1,
      remark: detail.remark || '',
    })
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('字典项详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  Object.assign(form, {
    dictType: props.dictType || '',
    dictLabel: '',
    dictValue: '',
    dictSort: 0,
    listClass: '',
    isDefault: 0,
    status: 1,
    remark: '',
  })
  formRef.value?.clearValidate()
  if (props.dataId) {
    loadDetail(props.dataId)
  }
})

const close = () => {
  emit('update:visible', false)
}

const onSubmit = () => {
  formRef.value.validate().then(() => {
    submitting.value = true
    const payload = {
      dictType: form.dictType,
      dictLabel: form.dictLabel.trim(),
      dictValue: form.dictValue.trim(),
      dictSort: form.dictSort,
      listClass: form.listClass || null,
      isDefault: form.isDefault,
      status: form.status,
      remark: form.remark || null,
    }
    return props.dataId ? updateDictData(props.dataId, payload) : addDictData(payload)
  }).then(() => {
    message.success(props.dataId ? '修改成功' : '新增成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    console.log('字典项保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}
</script>
