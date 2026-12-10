<template>
  <a-modal
      :visible="visible"
      :title="menuId ? '修改菜单' : '新增菜单'"
      width="680px"
      :confirm-loading="submitting"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
      <a-row :gutter="16">
        <a-col :span="12">
          <a-form-item label="上级菜单" name="parentId">
            <a-tree-select v-model:value="form.parentId" :tree-data="parentOptions" allow-clear
                           placeholder="不选表示根节点" tree-default-expand-all />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="菜单类型" name="menuType">
            <a-radio-group v-model:value="form.menuType">
              <a-radio value="M">目录</a-radio>
              <a-radio value="C">菜单</a-radio>
              <a-radio value="F">按钮</a-radio>
            </a-radio-group>
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="菜单名称" name="menuName">
            <a-input v-model:value="form.menuName" :maxlength="64" placeholder="请输入菜单名称" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="权限串" name="perms">
            <a-input v-model:value="form.perms" :maxlength="128" placeholder="如 system:user:add" />
          </a-form-item>
        </a-col>
        <a-col v-if="form.menuType !== 'F'" :span="12">
          <a-form-item label="路由路径" name="path">
            <a-input v-model:value="form.path" :maxlength="128" placeholder="如 system/user" />
          </a-form-item>
        </a-col>
        <a-col v-if="form.menuType === 'C'" :span="12">
          <a-form-item label="组件路径" name="component">
            <a-input v-model:value="form.component" :maxlength="128" placeholder="如 system/UserList" />
          </a-form-item>
        </a-col>
        <a-col v-if="form.menuType !== 'F'" :span="12">
          <a-form-item label="图标" name="icon">
            <a-input v-model:value="form.icon" :maxlength="64" placeholder="如 TeamOutlined" />
          </a-form-item>
        </a-col>
        <a-col :span="12">
          <a-form-item label="排序" name="sort">
            <a-input-number v-model:value="form.sort" :min="0" :precision="0" style="width: 100%" />
          </a-form-item>
        </a-col>
        <a-col v-if="form.menuType !== 'F'" :span="12">
          <a-form-item label="是否显示" name="visible">
            <a-radio-group v-model:value="form.visible">
              <a-radio :value="1">显示</a-radio>
              <a-radio :value="0">隐藏</a-radio>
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
import { addMenu, getMenuTree, updateMenu } from '@/api/system/menu.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  menuId: { type: [Number, String], default: null },
  parentId: { type: [Number, String], default: 0 },
})

const emit = defineEmits(['update:visible', 'saved'])

const formRef = ref()
const submitting = ref(false)
const parentOptions = ref([])
const allMenus = ref([])

const emptyForm = () => ({
  parentId: 0,
  menuName: '',
  menuType: 'C',
  perms: '',
  path: '',
  component: '',
  icon: '',
  sort: 0,
  visible: 1,
  status: 1,
  remark: '',
})
const form = reactive(emptyForm())

const formRules = {
  menuName: [{ required: true, whitespace: true, message: '请输入菜单名称', trigger: 'blur' }],
  menuType: [{ required: true, message: '请选择菜单类型', trigger: 'change' }],
  remark: [{ max: 500, message: '备注不能超过500个字符', trigger: 'blur' }],
}

/** 目录/菜单才能作为上级；同时排除当前节点及其子孙，避免父子成环 */
const collectSubtree = (nodes, targetId, inTarget = false) => {
  const ids = []
  for (const node of nodes || []) {
    const inside = inTarget || node.id === targetId
    if (inside) ids.push(node.id)
    ids.push(...collectSubtree(node.children, targetId, inside))
  }
  return ids
}

const buildOptions = (nodes, disabledIds) => (nodes || [])
    .filter(node => node.menuType !== 'F')
    .map(node => ({
      value: node.id,
      title: node.menuName,
      disabled: disabledIds.includes(node.id),
      children: buildOptions(node.children, disabledIds),
    }))

const loadParentOptions = () => {
  getMenuTree({}).then(res => {
    const tree = res.data.data || []
    allMenus.value = tree
    const disabledIds = props.menuId ? collectSubtree(tree, props.menuId) : []
    parentOptions.value = [{
      value: 0,
      title: '根节点',
      children: buildOptions(tree, disabledIds),
    }]
  }).catch(err => {
    console.log('上级菜单加载失败', err)
  })
}

const findMenu = (nodes, id) => {
  for (const node of nodes || []) {
    if (node.id === id) return node
    const hit = findMenu(node.children, id)
    if (hit) return hit
  }
  return null
}

const loadDetail = id => {
  getMenuTree({}).then(res => {
    const detail = findMenu(res.data.data || [], id)
    if (!detail) return
    Object.assign(form, {
      parentId: detail.parentId ?? 0,
      menuName: detail.menuName || '',
      menuType: detail.menuType || 'C',
      perms: detail.perms || '',
      path: detail.path || '',
      component: detail.component || '',
      icon: detail.icon || '',
      sort: detail.sort ?? 0,
      visible: detail.visible ?? 1,
      status: detail.status ?? 1,
      remark: detail.remark || '',
    })
    formRef.value?.clearValidate()
  }).catch(err => {
    console.log('菜单详情加载失败', err)
  })
}

watch(() => props.visible, visible => {
  if (!visible) return
  Object.assign(form, emptyForm())
  form.parentId = props.menuId ? 0 : (props.parentId || 0)
  formRef.value?.clearValidate()
  loadParentOptions()
  if (props.menuId) {
    loadDetail(props.menuId)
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
      menuName: form.menuName.trim(),
      menuType: form.menuType,
      perms: form.perms || null,
      path: form.menuType === 'F' ? null : (form.path || null),
      component: form.menuType === 'C' ? (form.component || null) : null,
      icon: form.menuType === 'F' ? null : (form.icon || null),
      sort: form.sort,
      visible: form.menuType === 'F' ? 0 : form.visible,
      status: form.status,
      remark: form.remark || null,
    }
    return props.menuId ? updateMenu(props.menuId, payload) : addMenu(payload)
  }).then(() => {
    message.success(props.menuId ? '修改成功' : '新增成功')
    emit('saved')
    close()
  }).catch(err => {
    if (err && err.errorFields) return
    console.log('菜单保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}
</script>
