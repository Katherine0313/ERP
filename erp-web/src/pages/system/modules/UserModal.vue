<template>
  <a-modal
      :visible="visible"
      :title="userId ? '修改用户' : '新增用户'"
      width="720px"
      :confirm-loading="submitting"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-row :gutter="16">
        <a-col :span="12">
          <a-form-item label="登录账号" name="username">
            <a-input v-model:value="form.username" :maxlength="50" placeholder="请输入登录账号" />
          </a-form-item>
        </a-col>
        <a-col v-if="!userId" :span="12">
          <a-form-item label="初始密码" name="password">
            <a-input-password v-model:value="form.password" :maxlength="20" placeholder="6-20 位" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="姓名" name="name">
            <a-input v-model:value="form.name" :maxlength="50" placeholder="请输入姓名" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="手机号" name="phone">
            <a-input v-model:value="form.phone" :maxlength="11" placeholder="请输入手机号" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="邮箱" name="email">
            <a-input v-model:value="form.email" :maxlength="100" placeholder="请输入邮箱" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="所属部门" name="deptId">
            <a-tree-select v-model:value="form.deptId" :tree-data="deptOptions" allow-clear
                           placeholder="请选择部门" tree-default-expand-all />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="角色" name="roleIds">
            <a-select v-model:value="form.roleIds" mode="multiple" allow-clear placeholder="请选择角色"
                      :options="roleOptions" option-filter-prop="label" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="零售改价" name="canModifyPrice">
            <a-radio-group v-model:value="form.canModifyPrice">
              <a-radio :value="1">允许</a-radio>
              <a-radio :value="0">不允许</a-radio>
            </a-radio-group>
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
import { computed, reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { addUser, getUser, updateUser } from '@/api/system/user.js'
import { getDeptTree } from '@/api/system/dept.js'
import { listRole } from '@/api/system/role.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  userId: { type: [Number, String], default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const deptOptions = ref([])
const roles = ref([])
const roleOptions = computed(() => roles.value.map(item => ({ value: item.id, label: item.roleName })))

const emptyForm = () => ({
  username: '',
  password: '',
  name: '',
  phone: '',
  email: '',
  deptId: undefined,
  roleIds: [],
  canModifyPrice: 0,
  status: 1,
  remark: '',
})
const form = reactive(emptyForm())

const formRules = computed(() => ({
  username: [{ required: true, whitespace: true, message: '请输入登录账号', trigger: 'blur' }],
  password: props.userId ? [] : [
    { required: true, message: '请输入初始密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需为 6-20 位', trigger: 'blur' },
  ],
  phone: [{ pattern: /^1\d{10}$/, message: '请输入正确的手机号', trigger: 'blur' }],
  remark: [{ max: 500, message: '备注不能超过500个字符', trigger: 'blur' }],
}))

const buildDeptOptions = nodes => (nodes || []).map(node => ({
  value: node.id,
  title: node.deptName,
  children: buildDeptOptions(node.children),
}))

const loadOptions = () => {
  getDeptTree({}).then(res => {
    deptOptions.value = buildDeptOptions(res.data.data)
  }).catch(err => {
    console.log('部门下拉加载失败', err)
  })
  listRole().then(res => {
    roles.value = res.data.data || []
  }).catch(err => {
    console.log('角色下拉加载失败', err)
  })
}

const loadDetail = id => {
  getUser(id).then(res => {
    const detail = res.data.data
    Object.assign(form, {
      username: detail.username || '',
      name: detail.name || '',
      phone: detail.phone || '',
      email: detail.email || '',
      deptId: detail.deptId ?? undefined,
      roleIds: detail.roleIds || [],
      canModifyPrice: detail.canModifyPrice ?? 0,
      status: detail.status ?? 1,
      remark: detail.remark || '',
    })
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('用户详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  Object.assign(form, emptyForm())
  formRef.value?.clearValidate()
  loadOptions()
  if (props.userId) {
    loadDetail(props.userId)
  }
})

const close = () => {
  emit('update:visible', false)
}

const onSubmit = () => {
  formRef.value.validate().then(() => {
    submitting.value = true
    const payload = {
      username: form.username.trim(),
      name: form.name || null,
      phone: form.phone || null,
      email: form.email || null,
      deptId: form.deptId ?? null,
      roleIds: form.roleIds,
      canModifyPrice: form.canModifyPrice,
      status: form.status,
      remark: form.remark || null,
    }
    // 修改时密码单独走「重置密码」，避免空字符串触发后端长度校验
    if (!props.userId) {
      payload.password = form.password
    }
    return props.userId ? updateUser(props.userId, payload) : addUser(payload)
  }).then(() => {
    message.success(props.userId ? '修改成功' : '新增成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    console.log('用户保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}
</script>
