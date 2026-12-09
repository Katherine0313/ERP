import request from '../request.js'

const BASE = '/api/admin/purchase/return'

/** 分页查询采购退货单 */
export function pagePurchaseReturn(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 采购退货单详情 */
export function getPurchaseReturn(id) {
    return request.get(`${BASE}/${id}`)
}

/** 新增采购退货单，返回 id */
export function addPurchaseReturn(data) {
    return request.post(BASE, data)
}

/** 修改采购退货单 */
export function updatePurchaseReturn(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 删除采购退货单 */
export function deletePurchaseReturn(id) {
    return request.delete(`${BASE}/${id}`)
}

/** 审核（冲减库存） */
export function auditPurchaseReturn(id) {
    return request.put(`${BASE}/${id}/audit`)
}

/** 反审核（回补库存） */
export function unauditPurchaseReturn(id) {
    return request.put(`${BASE}/${id}/unaudit`)
}

/** 作废 */
export function voidPurchaseReturn(id) {
    return request.put(`${BASE}/${id}/void`)
}
