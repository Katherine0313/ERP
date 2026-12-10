<template>
  <a-modal
      :visible="visible"
      :title="`分配菜单${role ? ' - ' + role.roleName : ''}`"
      width="560px"
      :confirm-loading="submitting"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="close"
  >
    <a-spin :spinning="loading">
      <div class="tree-wrap">
        <a-tree
            v-model:checkedKeys="checkedKeys"
            :tree-data="treeData"
            checkable
            default-expand-all
            :selectable="false"
            @check="onCheck"
        />
      </div>
    </a-spin>
  </a-modal>
</template>

<script setup>
import { ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { getRoleMenuTree, saveRoleMenus } from '@/api/system/role.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  role: { type: Object, default: null },
})

const emit = defineEmits(['update:visible', 'saved'])

const loading = ref(false)
const submitting = ref(false)
const treeData = ref([])
const checkedKeys = ref([])
const halfCheckedKeys = ref([])

const buildTree = nodes => (nodes || []).map(node => ({
  key: node.id,
  title: node.menuType === 'F' ? `${node.menuName}（按钮）` : node.menuName,
  children: buildTree(node.children),
}))

const loadData = () => {
  loading.value = true
  getRoleMenuTree(props.role.id).then(res => {
    const data = res.data.data || {}
    treeData.value = buildTree(data.menus)
    checkedKeys.value = data.checkedIds || []
    halfCheckedKeys.value = []
  }).catch(err => {
    message.error('菜单加载失败，请稍后重试')
    console.log('角色菜单加载失败', err)
  }).finally(() => {
    loading.value = false
  })
}

watch(() => props.visible, visible => {
  if (!visible || !props.role) return
  checkedKeys.value = []
  halfCheckedKeys.value = []
  treeData.value = []
  loadData()
})

const onCheck = (_, info) => {
  halfCheckedKeys.value = info.halfCheckedKeys || []
}

const close = () => {
  emit('update:visible', false)
}

const onSubmit = () => {
  submitting.value = true
  // 半选的父节点也要保存，否则菜单树会断链
  const menuIds = Array.from(new Set([...checkedKeys.value, ...halfCheckedKeys.value]))
  saveRoleMenus(props.role.id, menuIds).then(() => {
    message.success('授权成功，相关用户需重新登录后生效')
    emit('saved')
    close()
  }).catch(err => {
    console.log('角色菜单保存失败', err)
  }).finally(() => {
    submitting.value = false
  })
}
</script>

<style scoped>
.tree-wrap {
  max-height: 460px;
  overflow: auto;
}
</style>
