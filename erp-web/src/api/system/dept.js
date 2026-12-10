import request from '../request.js'

const BASE = '/api/admin/system/dept'

/** 部门树（不分页） */
export function getDeptTree(params) {
    return request.get(`${BASE}/tree`, { params })
}

/** 部门详情 */
export function getDept(id) {
    return request.get(`${BASE}/${id}`)
}

/** 新增部门 */
export function addDept(data) {
    return request.post(BASE, data)
}

/** 修改部门 */
export function updateDept(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 删除部门（软删除） */
export function deleteDept(id) {
    return request.delete(`${BASE}/${id}`)
}
