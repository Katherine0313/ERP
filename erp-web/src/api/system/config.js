import request from '../request.js'

const BASE = '/api/admin/system'

/** 系统配置列表 */
export function listSystemConfig() {
    return request.get(`${BASE}/config/list`)
}

/** 保存系统配置（只提交 id + configValue） */
export function saveSystemConfig(items) {
    return request.put(`${BASE}/config`, items)
}

/** 平台配置列表 */
export function listPlatformConfig() {
    return request.get(`${BASE}/platform/list`)
}

/** 保存平台配置（只提交 id + configValue） */
export function savePlatformConfig(items) {
    return request.put(`${BASE}/platform`, items)
}
