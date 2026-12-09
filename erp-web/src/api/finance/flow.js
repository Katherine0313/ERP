import request from '../request.js'

const BASE = '/api/admin/finance/flows'

/** 账户资金流水分页查询 */
export function pageFinanceFlow(params) {
  return request.get(`${BASE}/page`, { params })
}
