<template>
  <a-modal
      :visible="visible"
      :title="roleId ? '修改角色' : '新增角色'"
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
          <a-form-item label="角色编码" name="roleCode">
            <a-input v-model:value="form.roleCode" :maxlength="64" :disabled="roleId === 1"
                     placeholder="如 PURCHASER" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="角色名称" name="roleName">
            <a-input v-model:value="form.roleName" :maxlength="64" placeholder="请输入角色名称" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="数据范围" name="dataScope">
            <a-select v-model:value="form.dataScope" :options="DATA_SCOPES" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="排序" name="sort">
            <a-input-number v-model:value="form.sort" :min="0" :precision="0" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col :span="24">
          <a-form-item label="价格屏蔽（勾选后该角色看不到对应价格）" name="priceScopes">
            <a-checkbox-group v-model:value="form.priceScopes" :options="PRICE_SCOPES" />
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
import { addRole, pageRole, updateRole } from '@/api/system/role.js'

const DATA_SCOPES = [
  { value: 1, label: '本人' },
  { value: 2, label: '本部门' },
  { value: 3, label: '本部门及下级' },
  { value: 4, label: '全部' },
]
const PRICE_SCOPES = [
  { value: 'PURCHASE', label: '采购价' },
  { value: 'SALE', label: '销售价' },
  { value: 'RETAIL', label: '零售价' },
  { value: 'COST', label: '成本价' },
]

const props = defineProps({
  visible: { type: Boolean, default: false },
  roleId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)

const emptyForm = () => ({
  roleCode: '',
  roleName: '',
  dataScope: 4,
  priceScopes: [],
  sort: 0,
  status: 1,
  remark: '',
})
const form = reactive(emptyForm())

const formRules = {
  roleCode: [{ required: true, whitespace: true, message: '请输入角色编码', trigger: 'blur' }],
  roleName: [{ required: true, whitespace: true, message: '请输入角色名称', trigger: 'blur' }],
  remark: [{ max: 500, message: '备注不能超过500个字符', trigger: 'blur' }],
}

const loadDetail = id => {
  // 角色没有单独详情接口，从分页接口按 id 取一条即可（角色数量很少）
  pageRole({ keyword: '', pageNum: 1, pageSize: 100 }).then(res => {
    const detail = (res.data.data.records || []).find(item => item.id === id)
    if (!detail) return
    Object.assign(form, {
      roleCode: detail.roleCode || '',
      roleName: detail.roleName || '',
      dataScope: detail.dataScope ?? 4,
      priceScopes: detail.priceScope ? detail.priceScope.split(',').filter(Boolean) : [],
      sort: detail.sort ?? 0,
      status: detail.status ?? 1,
      remark: detail.remark || '',
    })
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('角色详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  Object.assign(form, emptyForm())
  formRef.value?.clearValidate()
  if (props.roleId) {
    loadDetail(props.roleId)
  }
})

const close = () => {
  emit('update:visible', false)
}

const onSubmit = () => {
  formRef.value.validate().then(() => {
    submitting.value = true
    const payload = {
      roleCode: form.roleCode.trim(),
      roleName: form.roleName.trim(),
      dataScope: form.dataScope,
      priceScope: form.priceScopes.join(','),
      sort: form.sort,
      status: form.status,
      remark: form.remark || null,
    }
    return props.roleId ? updateRole(props.roleId, payload) : addRole(payload)
  }).then(() => {
    message.success(props.roleId ? '修改成功' : '新增成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    console.log('角色保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}
</script>
