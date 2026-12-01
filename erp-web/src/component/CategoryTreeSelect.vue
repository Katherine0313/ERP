<script setup>
import { computed } from 'vue'

/**
 * 商品类目树形选择器。
 *
 * 传入后端 /tree 返回的树（id/name/children），用于商品新增、批量编辑和列表查询，
 * 保留类目的父子层级，替代原来的扁平 a-select。
 */
const props = defineProps({
  value: { type: [String, Number], default: undefined },
  treeData: { type: Array, default: () => [] },
  placeholder: { type: String, default: '请选择类目' },
  disabled: { type: Boolean, default: false },
  allowClear: { type: Boolean, default: true },
  showSearch: { type: Boolean, default: true },
  width: { type: String, default: '100%' },
})

const emit = defineEmits(['update:value', 'change'])

const fieldNames = { label: 'name', value: 'id', children: 'children' }

const selectStyle = computed(() => ({ width: props.width }))

function onChange(value) {
  emit('update:value', value)
  emit('change', value)
}
</script>

<template>
  <a-tree-select
      :value="value"
      :tree-data="treeData"
      :field-names="fieldNames"
      :placeholder="placeholder"
      :disabled="disabled"
      :allow-clear="allowClear"
      :show-search="showSearch"
      tree-node-filter-prop="name"
      tree-default-expand-all
      :style="selectStyle"
      :dropdown-style="{ maxHeight: '400px', overflow: 'auto' }"
      @change="onChange"
  />
</template>
