import request from '../request.js'

const BASE = '/api/admin/report/stock'

/** 进销存统计 */
export function reportInOut(params) {
    return request.get(`${BASE}/in-out`, { params })
}

/** 调拨明细 */
export function reportTransferDetail(params) {
    return request.get(`${BASE}/transfer/detail`, { params })
}
