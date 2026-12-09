import { ref, watch } from 'vue'

// 所有表格统一的默认每页条数
export const DEFAULT_PAGE_SIZE = 20
// 用户可自行选择的每页条数
export const PAGE_SIZE_OPTIONS = ['10', '20', '50', '100']
// 用户选择的每页条数（全局记忆，localStorage key）
const PAGE_SIZE_STORAGE_KEY = 'erp_page_size'

// 读取上次选择的每页条数，非法值回落到默认值
const readStoredPageSize = () => {
  const saved = localStorage.getItem(PAGE_SIZE_STORAGE_KEY)
  return PAGE_SIZE_OPTIONS.includes(saved) ? Number(saved) : DEFAULT_PAGE_SIZE
}

// 记录用户选择的每页条数，切换到其它表格后依然生效
const savePageSize = (size) => {
  if (!PAGE_SIZE_OPTIONS.includes(String(size))) return
  localStorage.setItem(PAGE_SIZE_STORAGE_KEY, String(size))
}

/**
 * 创建表格分页配置
 * 默认每页 20 条，用户可通过下拉自行切换（10/20/50/100），选择结果全局记忆
 * @param {object} extra 额外配置，会覆盖默认值
 * @returns {import('vue').Ref<{current: number, pageSize: number, total: number}>}
 */
export const createPagination = (extra = {}) => {
  const pagination = ref({
    current: 1,
    pageSize: readStoredPageSize(),
    total: 0,
    showSizeChanger: true,
    pageSizeOptions: PAGE_SIZE_OPTIONS,
    showTotal: total => `共 ${total} 条`,
    ...extra,
  })
  // 用户切换每页条数后全局记住
  watch(() => pagination.value.pageSize, size => savePageSize(size))
  return pagination
}
