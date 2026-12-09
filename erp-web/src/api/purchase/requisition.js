import request from '../request.js'

const BASE = '/api/admin/purchase/requisition'

/** 分页查询请购单 */
export function pageRequisition(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 请购单详情 */
export function getRequisition(id) {
    return request.get(`${BASE}/${id}`)
}

/** 新增请购单，返回 id */
export function addRequisition(data) {
    return request.post(BASE, data)
}

/** 修改请购单 */
export function updateRequisition(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 删除请购单 */
export function deleteRequisition(id) {
    return request.delete(`${BASE}/${id}`)
}

/** 审核 */
export function auditRequisition(id) {
    return request.put(`${BASE}/${id}/audit`)
}

/** 反审核 */
export function unauditRequisition(id) {
    return request.put(`${BASE}/${id}/unaudit`)
}

/** 作废 */
export function voidRequisition(id) {
    return request.put(`${BASE}/${id}/void`)
}

/** 转采购订单，返回采购订单 id */
export function toPurchaseOrder(id, data) {
    return request.post(`${BASE}/${id}/to-order`, data)
}
