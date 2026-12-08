import request from '@/api/request.js'

const BASE = '/api/admin/warehouse'

/** 库存结存分页 */
export function pageWarehouseStock(params) {
  return request.get(`${BASE}/stock/page`, { params })
}

/** 按商品跨仓汇总 */
export function warehouseStockSummary() {
  return request.get(`${BASE}/stock/summary`)
}

/** 库存流水分页 */
export function pageWarehouseStockFlow(params) {
  return request.get(`${BASE}/stock/flow/page`, { params })
}

/** 设置库存上下限 */
export function setWarehouseStockPolicy(data) {
  return request.put(`${BASE}/stock/policy`, data)
}

/** 库存调整 */
export function adjustWarehouseStock(data) {
  return request.post(`${BASE}/stock/adjust`, data)
}

/** 盘点快照 */
export function warehouseCheckSnapshot(params) {
  return request.get(`${BASE}/check/snapshot`, { params })
}

/** 库存预警 */
export function warehouseWarning() {
  return request.get(`${BASE}/report/warning`)
}

/** 出入库汇总 */
export function warehouseInOutReport(params) {
  return request.get(`${BASE}/report/in-out`, { params })
}
