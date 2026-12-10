import request from '../request.js'

const BASE = '/api/admin/system/role'

/** 角色分页 */
export function pageRole(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 角色下拉（登录即可） */
export function listRole() {
    return request.get(`${BASE}/list`)
}

/** 新增角色 */
export function addRole(data) {
    return request.post(BASE, data)
}

/** 修改角色 */
export function updateRole(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 删除角色（软删除） */
export function deleteRole(id) {
    return request.delete(`${BASE}/${id}`)
}

/** 角色授权菜单面板 */
export function getRoleMenuTree(id) {
    return request.get(`${BASE}/${id}/menu-tree`)
}

/** 保存角色菜单授权 */
export function saveRoleMenus(id, menuIds) {
    return request.put(`${BASE}/${id}/menu`, { menuIds })
}
