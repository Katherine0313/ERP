import request from '../request.js'

const BASE = '/api/admin/purchase/in'

/** 分页查询采购入库单 */
export function pagePurchaseIn(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 采购入库单详情 */
export function getPurchaseIn(id) {
    return request.get(`${BASE}/${id}`)
}

/** 原入库单可退明细 */
export function listInAvailableItems(id) {
    return request.get(`${BASE}/${id}/available-items`)
}

/** 新增采购入库单，返回 id */
export function addPurchaseIn(data) {
    return request.post(BASE, data)
}

/** 修改采购入库单 */
export function updatePurchaseIn(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 删除采购入库单 */
export function deletePurchaseIn(id) {
    return request.delete(`${BASE}/${id}`)
}

/** 审核（写库存） */
export function auditPurchaseIn(id) {
    return request.put(`${BASE}/${id}/audit`)
}

/** 反审核（冲销库存） */
export function unauditPurchaseIn(id) {
    return request.put(`${BASE}/${id}/unaudit`)
}

/** 作废 */
export function voidPurchaseIn(id) {
    return request.put(`${BASE}/${id}/void`)
}
