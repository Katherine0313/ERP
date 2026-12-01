import request from '../request.js'

const BASE = '/api/admin/customer'

/** 分页查询 */
export function pageCustomer(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 客户详情 */
export function getCustomer(id) {
    return request.get(`${BASE}/${id}`)
}

/** 启用客户下拉（给单据用） */
export function listCustomer(keyword) {
    return request.get(`${BASE}/list`, { params: { keyword } })
}

/** 新增 */
export function addCustomer(data) {
    return request.post(BASE, data)
}

/** 修改 */
export function updateCustomer(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 删除（软删） */
export function deleteCustomer(id) {
    return request.delete(`${BASE}/${id}`)
}

/** 单条启停 */
export function updateCustomerStatus(id, enabled) {
    return request.put(`${BASE}/${id}/status`, null, { params: { enabled } })
}

/** 批量启停 */
export function batchCustomerStatus(ids, enabled) {
    return request.put(`${BASE}/batch-status`, { ids, enabled })
}

/** 导出 Excel */
export function exportCustomer(params) {
    return request.get(`${BASE}/export`, { params, responseType: 'blob' })
}

/** 导入 Excel */
export function importCustomer(formData) {
    return request.post(`${BASE}/import`, formData)
}

/** 下载导入模板 */
export function downloadCustomerTemplate() {
    return request.get(`${BASE}/import/template`, { responseType: 'blob' })
}
