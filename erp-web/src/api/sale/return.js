import request from '../request.js'

const BASE = '/api/admin/sale/return'

/** 分页查询 */
export function pageSaleReturn(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 退货单详情（含明细、费用） */
export function getSaleReturn(id) {
    return request.get(`${BASE}/${id}`)
}

/** 源订单可退明细 */
export function getAvailableReturnItems(orderId) {
    return request.get(`${BASE}/available-items`, { params: { orderId } })
}

/** 新增（草稿） */
export function addSaleReturn(data) {
    return request.post(BASE, data)
}

/** 修改（仅草稿） */
export function updateSaleReturn(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 删除（软删，仅草稿） */
export function deleteSaleReturn(id) {
    return request.delete(`${BASE}/${id}`)
}

/** 审核 */
export function auditSaleReturn(id) {
    return request.put(`${BASE}/${id}/audit`)
}

/** 作废 */
export function voidSaleReturn(id) {
    return request.put(`${BASE}/${id}/void`)
}

/** 按电商订单拉取售后并建草稿 */
export function pullEcommerceAfterSale(orderNo) {
    return request.post(`${BASE}/pull-ecommerce`, null, { params: { orderNo } })
}

/** 导出 xlsx（双 Sheet） */
export function exportSaleReturn(params) {
    return request.get(`${BASE}/export`, { params, responseType: 'blob' })
}
