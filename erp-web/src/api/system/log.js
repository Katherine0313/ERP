import request from '../request.js'

const BASE = '/api/admin/system/log'

/** 操作日志分页 */
export function pageOperationLog(params) {
    return request.get(`${BASE}/operation/page`, { params })
}

/** 登录日志分页 */
export function pageLoginLog(params) {
    return request.get(`${BASE}/login/page`, { params })
}
