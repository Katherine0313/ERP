<template>
  <a-modal
      :visible="visible"
      :title="typeId ? '修改字典类型' : '新增字典类型'"
      width="520px"
      :confirm-loading="submitting"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-form-item label="字典编码" name="dictType">
        <a-input v-model:value="form.dictType" :maxlength="64" placeholder="如 order_status" />
      </a-form-item>
      <a-form-item label="字典名称" name="dictName">
        <a-input v-model:value="form.dictName" :maxlength="64" placeholder="请输入字典名称" />
      </a-form-item>
      <a-form-item label="状态" name="status">
        <a-radio-group v-model:value="form.status">
          <a-radio :value="1">正常</a-radio>
          <a-radio :value="0">停用</a-radio>
        </a-radio-group>
      </a-form-item>
      <a-form-item label="备注" name="remark">
        <a-textarea v-model:value="form.remark" :rows="3" :maxlength="500" show-count />
      </a-form-item>
    </a-form>
  </a-modal>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { addDictType, pageDictType, updateDictType } from '@/api/system/dict.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  typeId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const form = reactive({ dictType: '', dictName: '', status: 1, remark: '' })

const formRules = {
  dictType: [{ required: true, whitespace: true, message: '请输入字典编码', trigger: 'blur' }],
  dictName: [{ required: true, whitespace: true, message: '请输入字典名称', trigger: 'blur' }],
  remark: [{ max: 500, message: '备注不能超过500个字符', trigger: 'blur' }],
}

const loadDetail = id => {
  // 字典类型没有单独详情接口，从分页结果里取
  pageDictType({ pageNum: 1, pageSize: 100 }).then(res => {
    const detail = (res.data.data.records || []).find(item => item.id === id)
    if (!detail) return
    Object.assign(form, {
      dictType: detail.dictType || '',
      dictName: detail.dictName || '',
      status: detail.status ?? 1,
      remark: detail.remark || '',
    })
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('字典类型详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  Object.assign(form, { dictType: '', dictName: '', status: 1, remark: '' })
  formRef.value?.clearValidate()
  if (props.typeId) {
    loadDetail(props.typeId)
  }
})

const close = () => {
  emit('update:visible', false)
}

const onSubmit = () => {
  formRef.value.validate().then(() => {
    submitting.value = true
    const payload = {
      dictType: form.dictType.trim(),
      dictName: form.dictName.trim(),
      status: form.status,
      remark: form.remark || null,
    }
    return props.typeId ? updateDictType(props.typeId, payload) : addDictType(payload)
  }).then(() => {
    message.success(props.typeId ? '修改成功' : '新增成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    console.log('字典类型保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}
</script>
