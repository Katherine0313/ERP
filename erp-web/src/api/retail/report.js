import request from '../request.js'

const BASE = '/api/admin/retail/report'

/** 汇总：零售额/退货额/净额 */
export function getRetailReportSummary(params) {
    return request.get(`${BASE}/summary`, { params })
}

/** 按日趋势 */
export function getRetailReportTrend(params) {
    return request.get(`${BASE}/trend`, { params })
}

/** 按收银员 */
export function getRetailReportBySaler(params) {
    return request.get(`${BASE}/by-saler`, { params })
}

/** 按收款方式 / 退款方式 */
export function getRetailReportByPay(params) {
    return request.get(`${BASE}/by-pay`, { params })
}
