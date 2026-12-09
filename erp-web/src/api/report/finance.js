import request from '../request.js'

const BASE = '/api/admin/report/finance'

/** 账户统计 */
export function reportAccountStat(params) {
    return request.get(`${BASE}/account/stat`, { params })
}
