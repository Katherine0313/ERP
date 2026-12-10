import request from '../request.js'

const BASE = '/api/admin/system/plugin'

/** 插件分页 */
export function pagePlugin(params) {
    return request.get(`${BASE}/page`, { params })
}

/** 启动/停止插件：status 取 STARTED / STOPPED */
export function updatePluginStatus(id, status) {
    return request.put(`${BASE}/${id}/status`, null, { params: { status } })
}

/** 卸载插件（软删除） */
export function uninstallPlugin(id) {
    return request.delete(`${BASE}/${id}`)
}
