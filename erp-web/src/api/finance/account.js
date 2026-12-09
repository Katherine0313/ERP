import request from '../request.js'

const BASE = '/api/admin/finance/accounts'

/** 账户分页查询 */
export function pageFinanceAccount(params) {
  return request.get(`${BASE}/page`, { params })
}

/** 账户详情 */
export function getFinanceAccount(id) {
  return request.get(`${BASE}/${id}`)
}

/** 新增账户 */
export function addFinanceAccount(data) {
  return request.post(BASE, data)
}

/** 修改账户 */
export function updateFinanceAccount(id, data) {
  return request.put(`${BASE}/${id}`, data)
}

/** 删除账户 */
export function deleteFinanceAccount(id) {
  return request.delete(`${BASE}/${id}`)
}

/** 启用或停用账户 */
export function updateFinanceAccountStatus(id, status) {
  return request.put(`${BASE}/${id}/status`, null, { params: { status } })
}

/** 账户下拉列表 */
export function listFinanceAccount(params) {
  return request.get(`${BASE}/list`, { params })
}
