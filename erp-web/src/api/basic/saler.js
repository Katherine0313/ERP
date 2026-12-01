import request from '../request.js'

const BASE = '/api/admin/saler'

/** 分页查询 */
export function pageSaler(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 启用中的销售员下拉（给单据用） */
export function listSaler() {
    return request.get(`${BASE}/list`)
}

/** 销售员详情 */
export function getSaler(id) {
    return request.get(`${BASE}/${id}`)
}

/** 新增 */
export function addSaler(data) {
    return request.post(BASE, data)
}

/** 修改 */
export function updateSaler(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 单条启停 */
export function updateSalerStatus(id, enabled) {
    return request.put(`${BASE}/${id}/status`, null, { params: { enabled } })
}

/** 删除（软删） */
export function deleteSaler(id) {
    return request.delete(`${BASE}/${id}`)
}
