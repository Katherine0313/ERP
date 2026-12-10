import request from '../request.js'

const BASE = '/api/admin/system/tenant'

/** 租户分页 */
export function pageTenant(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 新增租户 */
export function addTenant(data) {
    return request.post(BASE, data)
}

/** 修改租户 */
export function updateTenant(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 删除租户（软删除） */
export function deleteTenant(id) {
    return request.delete(`${BASE}/${id}`)
}
