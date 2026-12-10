<template>
  <a-modal
      :visible="visible"
      :title="deptId ? '修改部门' : '新增部门'"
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
          <a-form-item label="上级部门" name="parentId">
            <a-tree-select v-model:value="form.parentId" :tree-data="parentOptions" allow-clear
                           placeholder="不选表示根部门" tree-default-expand-all />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="部门编码" name="deptCode">
            <a-input v-model:value="form.deptCode" :maxlength="32" placeholder="如 D001" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="部门名称" name="deptName">
            <a-input v-model:value="form.deptName" :maxlength="64" placeholder="请输入部门名称" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="负责人" name="leader">
            <a-input v-model:value="form.leader" :maxlength="32" placeholder="请输入负责人" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="联系电话" name="phone">
            <a-input v-model:value="form.phone" :maxlength="20" placeholder="请输入联系电话" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="排序" name="sort">
            <a-input-number v-model:value="form.sort" :min="0" :precision="0" style="width: 100%" />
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
import { addDept, getDept, getDeptTree, updateDept } from '@/api/system/dept.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  deptId: { type: [Number, String], default: null },
  parentId: { type: [Number, String], default: 0 },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const parentOptions = ref([])

const emptyForm = () => ({
  parentId: 0,
  deptCode: '',
  deptName: '',
  leader: '',
  phone: '',
  sort: 0,
  status: 1,
  remark: '',
})
const form = reactive(emptyForm())

const formRules = {
  deptCode: [{ required: true, whitespace: true, message: '请输入部门编码', trigger: 'blur' }],
  deptName: [{ required: true, whitespace: true, message: '请输入部门名称', trigger: 'blur' }],
  remark: [{ max: 500, message: '备注不能超过500个字符', trigger: 'blur' }],
}

/** 收集某节点及其全部下级的 id，编辑时禁止把这些节点选为上级 */
const collectSubtree = (nodes, targetId, inTarget = false) => {
  const ids = []
  for (const node of nodes || []) {
    const inside = inTarget || node.id === targetId
    if (inside) ids.push(node.id)
    ids.push(...collectSubtree(node.children, targetId, inside))
  }
  return ids
}

const buildOptions = (nodes, disabledIds) => (nodes || []).map(node => ({
  value: node.id,
  title: node.deptName,
  disabled: disabledIds.includes(node.id),
  children: buildOptions(node.children, disabledIds),
}))

const loadParentOptions = () => {
  getDeptTree({}).then(res => {
    const tree = res.data.data || []
    const disabledIds = props.deptId ? collectSubtree(tree, props.deptId) : []
    parentOptions.value = [{
      value: 0,
      title: '根部门',
      children: buildOptions(tree, disabledIds),
    }]
  }).catch(err => {
    console.log('上级部门加载失败', err)
  })
}

const loadDetail = id => {
  getDept(id).then(res => {
    const detail = res.data.data
    Object.assign(form, {
      parentId: detail.parentId ?? 0,
      deptCode: detail.deptCode || '',
      deptName: detail.deptName || '',
      leader: detail.leader || '',
      phone: detail.phone || '',
      sort: detail.sort ?? 0,
      status: detail.status ?? 1,
      remark: detail.remark || '',
    })
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('部门详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  Object.assign(form, emptyForm())
  form.parentId = props.deptId ? 0 : (props.parentId || 0)
  formRef.value?.clearValidate()
  loadParentOptions()
  if (props.deptId) {
    loadDetail(props.deptId)
  }
})

const close = () => {
  emit('update:visible', false)
}

const onSubmit = () => {
  formRef.value.validate().then(() => {
    submitting.value = true
    const payload = {
      parentId: form.parentId || 0,
      deptCode: form.deptCode.trim(),
      deptName: form.deptName.trim(),
      leader: form.leader || null,
      phone: form.phone || null,
      sort: form.sort,
      status: form.status,
      remark: form.remark || null,
    }
    return props.deptId ? updateDept(props.deptId, payload) : addDept(payload)
  }).then(() => {
    message.success(props.deptId ? '修改成功' : '新增成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    console.log('部门保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}
</script>
