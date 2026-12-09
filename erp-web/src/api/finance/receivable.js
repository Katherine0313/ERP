import request from '../request.js'

const BASE = '/api/admin/finance/receivables'

/** 应收分页查询 */
export function pageFinanceReceivable(params) {
  return request.get(`${BASE}/page`, { params })
}

/** 查询客户可核销应收，params 可包含 customerId、balanceSign */
export function listOpenFinanceReceivable(params) {
  return request.get(`${BASE}/open`, { params })
}

/** 客户对账单 */
export function getCustomerStatement(customerId, params) {
  return request.get(`${BASE}/customers/${customerId}/statement`, { params })
}

/** 应收详情 */
export function getFinanceReceivable(id) {
  return request.get(`${BASE}/${id}`)
}
