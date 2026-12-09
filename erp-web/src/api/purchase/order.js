import request from '../request.js'

const BASE = '/api/admin/purchase/order'

/** 分页查询采购订单 */
export function pagePurchaseOrder(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 采购订单详情 */
export function getPurchaseOrder(id) {
    return request.get(`${BASE}/${id}`)
}

/** 可入库订单下拉 */
export function listOpenPurchaseOrder(params) {
    return request.get(`${BASE}/open`, { params })
}

/** 订单可入库明细 */
export function listOrderAvailableItems(id) {
    return request.get(`${BASE}/${id}/available-items`)
}

/** 采购取价 */
export function getPurchasePrice(params) {
    return request.get(`${BASE}/price`, { params })
}

/** 新增采购订单，返回 id */
export function addPurchaseOrder(data) {
    return request.post(BASE, data)
}

/** 修改采购订单 */
export function updatePurchaseOrder(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 删除采购订单 */
export function deletePurchaseOrder(id) {
    return request.delete(`${BASE}/${id}`)
}

/** 审核 */
export function auditPurchaseOrder(id) {
    return request.put(`${BASE}/${id}/audit`)
}

/** 反审核 */
export function unauditPurchaseOrder(id) {
    return request.put(`${BASE}/${id}/unaudit`)
}

/** 作废 */
export function voidPurchaseOrder(id) {
    return request.put(`${BASE}/${id}/void`)
}
