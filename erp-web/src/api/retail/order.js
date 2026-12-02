import request from '../request.js'

const BASE = '/api/admin/retail/order'

/** 分页查询零售单 */
export function pageRetailOrder(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 零售单详情（含明细） */
export function getRetailOrder(id) {
    return request.get(`${BASE}/${id}`)
}

/** 开单 SKU 搜索：keyword 匹配编码 / 条码 / 名称 / 助记码 */
export function searchRetailSku(keyword) {
    return request.get(`${BASE}/sku-options`, { params: { keyword } })
}

/** 查询 SKU 可用库存（depotId 不传按默认仓） */
export function getRetailStock(skuId, depotId) {
    return request.get(`${BASE}/stock`, { params: { skuId, depotId } })
}

/** 新增（auditImmediately=true 保存后立即审核） */
export function addRetailOrder(data) {
    return request.post(BASE, data)
}

/** 修改草稿 */
export function updateRetailOrder(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 删除草稿（软删） */
export function deleteRetailOrder(id) {
    return request.delete(`${BASE}/${id}`)
}

/** 审核 */
export function auditRetailOrder(id) {
    return request.put(`${BASE}/${id}/audit`)
}

/** 反审核 */
export function unauditRetailOrder(id) {
    return request.put(`${BASE}/${id}/unaudit`)
}

/** 作废 */
export function voidRetailOrder(id) {
    return request.put(`${BASE}/${id}/void`)
}

/** 导出零售单（返回 xlsx blob） */
export function exportRetailOrder(params) {
    return request.get(`${BASE}/export`, { params, responseType: 'blob' })
}
