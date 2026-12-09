import request from '../request.js'

const BASE = '/api/admin/report/sale'

/** 销售统计 */
export function reportSaleStat(params) {
    return request.get(`${BASE}/stat`, { params })
}
