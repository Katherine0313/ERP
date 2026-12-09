import request from '../request.js'

const BASE = '/api/admin/finance/inout-items'

/** 收支类别分页查询 */
export function pageFinanceInoutItem(params) {
  return request.get(`${BASE}/page`, { params })
}

/** 收支类别下拉列表 */
export function listFinanceInoutItem(params) {
  return request.get(`${BASE}/list`, { params })
}

/** 收支类别详情 */
export function getFinanceInoutItem(id) {
  return request.get(`${BASE}/${id}`)
}

/** 新增收支类别 */
export function addFinanceInoutItem(data) {
  return request.post(BASE, data)
}

/** 修改收支类别 */
export function updateFinanceInoutItem(id, data) {
  return request.put(`${BASE}/${id}`, data)
}

/** 删除收支类别 */
export function deleteFinanceInoutItem(id) {
  return request.delete(`${BASE}/${id}`)
}

/** 启用或停用收支类别 */
export function updateFinanceInoutItemStatus(id, status) {
  return request.put(`${BASE}/${id}/status`, null, { params: { status } })
}
