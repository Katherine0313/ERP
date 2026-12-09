import request from '../request.js'

const BASE = '/api/admin/report/purchase'

/** 采购统计 */
export function reportPurchaseStat(params) {
    return request.get(`${BASE}/stat`, { params })
}

/** 供应商对账 */
export function reportSupplierStatement(params) {
    return request.get(`${BASE}/supplier/statement`, { params })
}
