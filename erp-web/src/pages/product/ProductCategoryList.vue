<template>
  <div class="category-page">
    <!-- 左侧：类目树 -->
    <a-card class="tree-card" :bordered="false" title="商品类别">
      <a-input v-model:value="treeSearch" placeholder="搜索类目名称" allow-clear class="tree-search" />
      <a-spin :spinning="loading">
        <a-tree v-if="treeData.length > 0" :tree-data="searchedTreeData" :selected-keys="selectedKeys"
                :expanded-keys="expandedKeys" :checked-keys="checkedKeys" checkable check-strictly block-node
                @select="onTreeSelect" @expand="onExpand" @check="onCheck" />
        <a-empty v-else description="暂无类目，请先新增" />
      </a-spin>
    </a-card>

    <!-- 右侧：类目表单 -->
    <a-card class="form-card" :bordered="false" :title="formTitle">
      <a-space>
        <a-button type="primary" size="small" @click="onCreate">新增</a-button>
        <a-button size="small" danger @click="onDelete">删除</a-button>
        <a-button size="small" danger @click="onBatchDelete">批量删除</a-button>
        <a-dropdown>
          <a-button size="small">树操作 ▾</a-button>
          <template #overlay>
            <a-menu @click="onTreeMenuClick">
              <a-menu-item key="expandAll">展开所有</a-menu-item>
              <a-menu-item key="closeAll">合并所有</a-menu-item>
              <a-menu-item key="checkAll">全部勾选</a-menu-item>
              <a-menu-item key="cancelCheckAll">取消全选</a-menu-item>
            </a-menu>
          </template>
        </a-dropdown>
        <a-button size="small" @click="loadTree">刷新</a-button>
      </a-space>

      <a-empty v-if="!creating && !currentNode" description="请先在左侧选择类目" />
      <a-form v-else ref="formRef" :model="form" :rules="formRules" layout="vertical">
        <a-form-item label="类目名称" name="name">
          <a-input v-model:value="form.name" placeholder="请输入类目名称" allow-clear />
        </a-form-item>
        <a-form-item label="上级类目">
          <a-tree-select v-model:value="form.parentId" :tree-data="treeData"
                         :field-names="{ label: 'title', value: 'key', children: 'children' }"
                         placeholder="不选则为顶级类目" allow-clear show-search tree-default-expand-all
                         @change="onParentChange" />
        </a-form-item>
        <a-form-item label="类目编号">
          <a-input v-model:value="form.serialNo" placeholder="请输入类目编号" allow-clear />
        </a-form-item>
        <a-form-item label="显示顺序" name="sort">
          <a-input-number v-model:value="form.sort" :placeholder="`留空排到最后（${sortRange.min} ~ ${sortRange.max}），重复时自动对调`"
                          :min="sortRange.min" :precision="0" style="width: 100%" />
        </a-form-item>
        <a-form-item label="备注">
          <a-textarea v-model:value="form.remark" placeholder="请输入备注" :rows="3" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" :loading="saving" @click="onSave">保存</a-button>
        </a-form-item>
      </a-form>
    </a-card>
  </div>
</template>
<script setup>
import { computed, reactive, ref, watch } from 'vue'
// 导入消息组件
import { message, Modal } from 'ant-design-vue'
import {
  addCategory,
  batchDeleteCategory,
  deleteCategory,
  treeCategory,
  updateCategory,
} from '@/api/product/category.js'

// 左侧树
const treeData = ref([])
const loading = ref(false)
const selectedKeys = ref([])
const expandedKeys = ref([])
const treeSearch = ref('')
// 勾选采用 checkStrictly：父子独立，批量删除时只删真正勾选的节点
const checkedKeys = ref({ checked: [], halfChecked: [] })
const allTreeKeys = ref([])

// 右侧表单
// creating：区分新增与修改；选中节点后表单直接可编辑，保存时按 creating 走不同接口
const creating = ref(false)
const saving = ref(false)
const form = reactive({
  id: null,
  parentId: 0,
  name: '',
  serialNo: '',
  sort: null,
  remark: '',
})
const formRef = ref()

// 在树里按 id 找节点
const findNode = (nodes, id) => {
  for (const node of nodes) {
    if (node.key === id) return node
    if (node.children && node.children.length > 0) {
      const hit = findNode(node.children, id)
      if (hit) return hit
    }
  }
  return null
}
// 在树里按 id 找名称
const findNameById = (nodes, id) => {
  const node = findNode(nodes, id)
  return node ? node.title : '-'
}

// 同级重名校验：直接用已加载的树判断，后端仍有权威校验
const validateName = (rule, value) => {
  if (!value) return Promise.resolve()
  const siblings = form.parentId === 0
      ? treeData.value
      : (findNode(treeData.value, form.parentId)?.children || [])
  const duplicated = siblings.some(node => node.title === value.trim() && node.key !== form.id)
  return duplicated
      ? Promise.reject(new Error('同级下已存在同名类目'))
      : Promise.resolve()
}
// 可填的排序范围：新增或换上级时最大为同级数量+1，编辑同上级时最大为同级数量
const sortRange = computed(() => {
  const siblings = form.parentId === 0
      ? treeData.value
      : (findNode(treeData.value, form.parentId)?.children || [])
  const originalParentId = form.id ? (findNode(treeData.value, form.id)?.raw?.parentId || 0) : null
  const inserting = !form.id || originalParentId !== form.parentId
  return { min: 1, max: Math.max(1, siblings.length + (inserting ? 1 : 0)) }
})

// 排序值只校验范围，重复时由后端自动对调
const validateSort = (rule, value) => {
  if (value === null || value === undefined) return Promise.resolve()
  const { min, max } = sortRange.value
  return value >= min && value <= max
      ? Promise.resolve()
      : Promise.reject(new Error(`排序值应在 ${min} ~ ${max} 之间`))
}

const formRules = {
  name: [
    { required: true, message: '请输入类目名称', trigger: 'blur' },
    { validator: validateName, trigger: 'blur' },
  ],
  sort: [{ validator: validateSort, trigger: 'change' }],
}

// 树标题：新增时显示「新增类目 - 上级：xxx」
const formTitle = computed(() => {
  if (creating.value) {
    const parentName = form.parentId === 0 ? '顶级' : findNameById(treeData.value, form.parentId)
    return `新增类目（上级：${parentName}）`
  }
  return '类目信息'
})
// 当前选中的节点
const currentNode = computed(() => {
  if (selectedKeys.value.length === 0) return null
  return findNode(treeData.value, selectedKeys.value[0])
})

// 后端 /tree 返回的是嵌套结构，这里转成 a-tree 需要的 key/title/children 格式
const buildTree = (treeList) => {
  const result = []
  for (const item of treeList) {
    const node = {
      key: item.id,
      title: item.name,
      raw: item,
      children: [],
    }
    if (item.children && item.children.length > 0) {
      node.children = buildTree(item.children)
    }
    result.push(node)
  }
  return result
}
// 按关键字过滤树，命中节点及其父链保留
const filterTree = (nodes, keyword) => {
  if (!keyword) return nodes
  const result = []
  for (const node of nodes) {
    const children = filterTree(node.children || [], keyword)
    const hit = node.title.includes(keyword)
    if (hit || children.length > 0) {
      result.push({ ...node, children })
    }
  }
  return result
}
// 收集树的全部节点 key，用于展开/收起/全选
const collectAllKeys = (nodes) => {
  const result = []
  for (const node of nodes) {
    result.push(node.key)
    if (node.children && node.children.length > 0) {
      result.push(...collectAllKeys(node.children))
    }
  }
  return result
}

// 加载类目树
const loadTree = () => {
  loading.value = true
  return treeCategory()
      .then(res => {
        const flatList = res.data.data
        const allNodes = buildTree(flatList)
        treeData.value = allNodes
        allTreeKeys.value = collectAllKeys(allNodes)
        checkedKeys.value = { checked: [], halfChecked: [] }
        // 默认展开第一层
        expandedKeys.value = allNodes.map(node => node.key)
      })
      .catch(err => {
        message.error('类目树加载失败')
        console.log('类目树加载失败', err)
      })
      .finally(() => {
        loading.value = false
      })
}

// 搜索时自动展开命中节点所在的父链，清空搜索后恢复默认展开第一层
const searchedTreeData = computed(() => filterTree(treeData.value, treeSearch.value.trim()))
watch(treeSearch, keyword => {
  if (keyword.trim()) {
    expandedKeys.value = collectAllKeys(searchedTreeData.value)
  } else {
    expandedKeys.value = treeData.value.map(node => node.key)
  }
})

// 用节点数据回填表单
const syncFormFromNode = (node) => {
  const raw = node.raw
  form.id = raw.id
  form.parentId = raw.parentId || 0
  form.name = raw.name
  form.serialNo = raw.serialNo || ''
  form.sort = raw.sort ?? null
  form.remark = raw.remark || ''
  creating.value = false
  formRef.value?.clearValidate()
}
// 清空表单
const resetForm = () => {
  form.id = null
  form.parentId = 0
  form.name = ''
  form.serialNo = ''
  form.sort = null
  form.remark = ''
  formRef.value?.clearValidate()
}

// 树节点选中变化
const onTreeSelect = (keys) => {
  selectedKeys.value = keys
  if (keys.length === 0) {
    creating.value = false
    resetForm()
    return
  }
  const node = currentNode.value
  if (node) syncFormFromNode(node)
}
// 新增：上级默认取当前选中节点
const onCreate = () => {
  creating.value = true
  form.id = null
  form.parentId = currentNode.value ? currentNode.value.raw.id : 0
  form.name = ''
  form.serialNo = ''
  form.sort = null
  form.remark = ''
  formRef.value?.clearValidate()
}
// 保存：先校验表单，再按新增/修改走对应接口
const onSave = () => {
  const wasCreate = creating.value
  formRef.value.validate()
      .then(() => {
        saving.value = true
        const payload = {
          parentId: form.parentId,
          name: form.name.trim(),
          serialNo: form.serialNo,
          sort: form.sort ?? null,
          remark: form.remark,
        }
        return wasCreate
            ? addCategory(payload)
            : updateCategory(form.id, payload)
      })
      .then(() => {
        message.success(wasCreate ? '新增成功' : '修改成功')
        if (wasCreate) {
          // 新增接口不返回 id，清空表单回到未选中状态
          selectedKeys.value = []
          creating.value = false
          resetForm()
        }
        return loadTree().then(() => {
          if (!wasCreate) {
            // 修改后按最新数据回填，避免表单停留在旧值
            const node = findNode(treeData.value, form.id)
            if (node) syncFormFromNode(node)
          }
        })
      })
      .catch(err => {
        // 表单校验失败时不提示，只处理接口错误
        if (err && err.errorFields) return
        // 400 的业务提示已由 request 拦截器统一弹出，这里不再重复
        if (err && err.response && err.response.status === 400) return
        message.error('保存失败')
        console.log('类目保存失败', err)
      })
      .finally(() => {
        saving.value = false
      })
}
// 删除当前选中类目
const onDelete = () => {
  if (!currentNode.value) {
    message.warning('请先选择要删除的类目')
    return
  }
  const raw = currentNode.value.raw
  Modal.confirm({
    title: '删除确认',
    content: `确定要删除类目「${raw.name}」吗？`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      deleteCategory(raw.id)
          .then(() => {
            message.success('删除成功')
            selectedKeys.value = []
            creating.value = false
            resetForm()
            loadTree()
          })
          .catch(err => {
            message.error('删除失败')
            console.log('类目删除失败', err)
          })
    },
  })
}

// 树操作
const onParentChange = (value) => {
  form.parentId = value
}
const onExpand = (keys) => {
  expandedKeys.value = keys
}
// checkStrictly 下 checkedKeys 为 {checked, halfChecked}
const onCheck = (keys) => {
  checkedKeys.value = keys
}
const expandAll = () => {
  expandedKeys.value = [...allTreeKeys.value]
}
const closeAll = () => {
  expandedKeys.value = []
}
const checkAll = () => {
  checkedKeys.value = { checked: [...allTreeKeys.value], halfChecked: [] }
}
const cancelCheckAll = () => {
  checkedKeys.value = { checked: [], halfChecked: [] }
}
const onTreeMenuClick = ({ key }) => {
  const actions = { expandAll, closeAll, checkAll, cancelCheckAll }
  actions[key]?.()
}

// 批量删除勾选的类目
const onBatchDelete = () => {
  const keys = checkedKeys.value.checked || []
  if (keys.length === 0) {
    message.warning('请先勾选要删除的类目')
    return
  }
  Modal.confirm({
    title: '批量删除确认',
    content: `确定要删除选中的 ${keys.length} 个类目吗？`,
    okText: '确定',
    cancelText: '取消',
    okType: 'danger',
    onOk() {
      batchDeleteCategory(keys.join(','))
          .then(() => {
            message.success(`已删除 ${keys.length} 个类目`)
            selectedKeys.value = []
            creating.value = false
            resetForm()
            loadTree()
          })
          .catch(err => {
            message.error('批量删除失败')
            console.log('类目批量删除失败', err)
          })
    },
  })
}

// 页面加载时拉一次
loadTree()
</script>
<style scoped>
.category-page {
  display: flex;
  gap: 16px;
  align-items: flex-start;
}

.tree-card {
  width: 320px;
  flex-shrink: 0;
}

.form-card {
  flex: 1;
  min-width: 0;
}

.tree-search {
  margin-bottom: 12px;
}
</style>
