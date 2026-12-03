import request from '../request.js'

const BASE = '/api/admin/customer'

/** 客户渠道账号列表 */
export function listCustomerChannel(customerId) {
    return request.get(`${BASE}/${customerId}/channels`)
}

/** 新增渠道账号绑定 */
export function addCustomerChannel(customerId, data) {
    return request.post(`${BASE}/${customerId}/channels`, data)
}

/** 启用 / 停用渠道账号 */
export function updateCustomerChannelStatus(customerId, id, enabled) {
    return request.put(`${BASE}/${customerId}/channels/${id}/status`, null, { params: { enabled } })
}

/** 解绑渠道账号 */
export function deleteCustomerChannel(customerId, id) {
    return request.delete(`${BASE}/${customerId}/channels/${id}`)
}
