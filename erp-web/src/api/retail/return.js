import request from '../request.js'

const BASE = '/api/admin/retail/return'

/** 分页查询零售退货单 */
export function pageRetailReturn(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 零售退货单详情（含明细） */
export function getRetailReturn(id) {
    return request.get(`${BASE}/${id}`)
}

/** 按小票号查原单与可退金额上限 */
export function getRetailReturnSourceOrder(orderNo) {
    return request.get(`${BASE}/source-order`, { params: { orderNo } })
}

/** 退货模块配置（无原单退货开关） */
export function getRetailReturnConfig() {
    return request.get(`${BASE}/config`)
}

/** 原单可退明细（含已售/已退/可退） */
export function getRetailReturnAvailableItems(orderId, excludeReturnId) {
    return request.get(`${BASE}/available-items`, {
        params: { orderId, excludeReturnId }
    })
}

/** 新增（auditImmediately=true 保存后立即审核） */
export function addRetailReturn(data) {
    return request.post(BASE, data)
}

/** 修改草稿 */
export function updateRetailReturn(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 删除草稿（软删） */
export function deleteRetailReturn(id) {
    return request.delete(`${BASE}/${id}`)
}

/** 审核 */
export function auditRetailReturn(id) {
    return request.put(`${BASE}/${id}/audit`)
}

/** 反审核 */
export function unauditRetailReturn(id) {
    return request.put(`${BASE}/${id}/unaudit`)
}

/** 作废 */
export function voidRetailReturn(id) {
    return request.put(`${BASE}/${id}/void`)
}

/** 导出退货单（返回 xlsx blob） */
export function exportRetailReturn(params) {
    return request.get(`${BASE}/export`, { params, responseType: 'blob' })
}
