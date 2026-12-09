import request from '../request.js'

const BASE = '/api/admin/supplier'

/** 分页查询 */
export function pageSupplier(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 供应商详情 */
export function getSupplier(id) {
    return request.get(`${BASE}/${id}`)
}

/** 启用供应商下拉（给采购单据用） */
export function listSupplier(keyword) {
    return request.get(`${BASE}/list`, { params: { keyword } })
}

/** 新增 */
export function addSupplier(data) {
    return request.post(BASE, data)
}

/** 修改 */
export function updateSupplier(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 单条启停 */
export function updateSupplierStatus(id, enabled) {
    return request.put(`${BASE}/${id}/status`, null, { params: { enabled } })
}

/** 删除（软删） */
export function deleteSupplier(id) {
    return request.delete(`${BASE}/${id}`)
}
