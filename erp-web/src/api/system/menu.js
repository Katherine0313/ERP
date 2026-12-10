import request from '../request.js'

const BASE = '/api/admin/system/menu'

/** 当前用户可见菜单（侧边栏数据源） */
export function getCurrentUserMenus() {
    return request.get(`${BASE}/current-user`)
}

/** 全量菜单树（含按钮） */
export function getMenuTree(params) {
    return request.get(`${BASE}/tree`, { params })
}

/** 新增菜单 */
export function addMenu(data) {
    return request.post(BASE, data)
}

/** 修改菜单 */
export function updateMenu(id, data) {
    return request.put(`${BASE}/${id}`, data)
}

/** 删除菜单（软删除） */
export function deleteMenu(id) {
    return request.delete(`${BASE}/${id}`)
}
