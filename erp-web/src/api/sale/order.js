import request from '../request.js'

const BASE = '/api/admin/sale/order'

/** 分页查询 */
export function pageSaleOrder(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 订单详情（含明细） */
export function getSaleOrder(id) {
    return request.get(`${BASE}/${id}`)
}

/** 取价：params = { customerId, skuId, unitId } */
export function getSalePrice(params) {
    return request.get(`${BASE}/price`, { params })
}

/** 新增 */
export function addSaleOrder(data) {
    return request.post(BASE, data)
}

/** 修改（仅草稿） */
export function updateSaleOrder(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 删除（软删，仅草稿） */
export function deleteSaleOrder(id) {
    return request.delete(`${BASE}/${id}`)
}

/** 审核 */
export function auditSaleOrder(id) {
    return request.put(`${BASE}/${id}/audit`)
}

/** 反审核 */
export function unauditSaleOrder(id) {
    return request.put(`${BASE}/${id}/unaudit`)
}

/** 作废 */
export function voidSaleOrder(id) {
    return request.put(`${BASE}/${id}/void`)
}
