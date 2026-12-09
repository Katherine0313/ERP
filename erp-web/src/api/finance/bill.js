import request from '../request.js'

const BASE = '/api/admin/finance/bills'

/** 资金单分页查询 */
export function pageFinanceBill(params) {
  return request.get(`${BASE}/page`, { params })
}

/** 资金单详情（主单、分录、流水、核销） */
export function getFinanceBill(id) {
  return request.get(`${BASE}/${id}`)
}

/** 新增资金单草稿 */
export function addFinanceBill(data) {
  return request.post(BASE, data)
}

/** 修改资金单草稿 */
export function updateFinanceBill(id, data) {
  return request.put(`${BASE}/${id}`, data)
}

/** 审核资金单，可在审核时提交应收核销 */
export function auditFinanceBill(id, data = { settlements: [] }) {
  return request.put(`${BASE}/${id}/audit`, data)
}

/** 冲销已审核资金单 */
export function reverseFinanceBill(id) {
  return request.put(`${BASE}/${id}/reverse`)
}

/** 作废资金单草稿 */
export function voidFinanceBill(id) {
  return request.put(`${BASE}/${id}/void`)
}

/** 删除资金单草稿 */
export function deleteFinanceBill(id) {
  return request.delete(`${BASE}/${id}`)
}
