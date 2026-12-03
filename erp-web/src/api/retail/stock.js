import request from '../request.js'

const BASE = '/api/admin/retail/stock'

/** 库存列表（JOIN SKU / 商品名称），返回 { openingDone, total, rows } */
export function listRetailStock(params) {
    return request.get(`${BASE}/list`, { params })
}

/** 库存流水分页 */
export function pageRetailStockFlow(params) {
    return request.get(`${BASE}/flow/page`, { params })
}

/** 期初录入 / 调整库存 */
export function adjustRetailStock(data) {
    return request.post(`${BASE}/adjust`, data)
}
