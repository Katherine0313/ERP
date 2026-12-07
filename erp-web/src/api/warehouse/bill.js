import request from '../request.js'

const BILL = '/api/admin/warehouse/bill'
const DEPOT = '/api/admin/warehouse/depot'

/** 分页查询库存单据（billType 必传） */
export function pageStockBill(params) {
    return request.get(`${BILL}/page`, { params })
}

/** 库存单据详情（含明细） */
export function getStockBill(id) {
    return request.get(`${BILL}/${id}`)
}

/** 新增草稿（auditImmediately=true 保存后立即审核） */
export function addStockBill(data) {
    return request.post(BILL, data)
}

/** 修改草稿 */
export function updateStockBill(id, data) {
    return request.put(`${BILL}/${id}`, data)
}

/** 删除草稿/已作废单据 */
export function deleteStockBill(id) {
    return request.delete(`${BILL}/${id}`)
}

/** 审核 */
export function auditStockBill(id) {
    return request.post(`${BILL}/${id}/audit`)
}

/** 反审核 */
export function unauditStockBill(id) {
    return request.post(`${BILL}/${id}/unaudit`)
}

/** 作废 */
export function voidStockBill(id) {
    return request.post(`${BILL}/${id}/void`)
}

/** 仓库下拉 */
export function listDepotOptions(params) {
    return request.get(`${DEPOT}/list`, { params })
}

/** 单据 SKU 搜索：编码 / 条码 / 名称 / 助记码，复用零售开单的搜索接口 */
export function searchStockSku(keyword) {
    return request.get('/api/admin/retail/order/sku-options', { params: { keyword } })
}

/** 查询 SKU 在指定仓库的库存 */
export function getSkuStock(skuId, depotId) {
    return request.get('/api/admin/retail/order/stock', { params: { skuId, depotId } })
}
