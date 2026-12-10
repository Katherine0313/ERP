import request from '../request.js'

const BASE = '/api/admin/system/user'

/** 当前登录用户（含角色、权限、菜单） */
export function getCurrentUser() {
    return request.get(`${BASE}/current`)
}

/** 用户分页 */
export function pageUser(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 用户详情 */
export function getUser(id) {
    return request.get(`${BASE}/${id}`)
}

/** 新增用户 */
export function addUser(data) {
    return request.post(BASE, data)
}

/** 修改用户 */
export function updateUser(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 启用/停用 */
export function updateUserStatus(id, status) {
    return request.put(`${BASE}/${id}/status`, null, { params: { status } })
}

/** 重置密码 */
export function resetUserPassword(id, password) {
    return request.put(`${BASE}/${id}/password`, { password })
}

/** 删除用户（软删除） */
export function deleteUser(id) {
    return request.delete(`${BASE}/${id}`)
}
