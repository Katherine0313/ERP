import request from '../request.js'

const BASE = '/api/admin/sale/integration/ecommerce'

// ---------------- 映射维护 ----------------
export function pageMapping(params) {
    return request.get(`${BASE}/mappings`, { params })
}

export function createMapping(data) {
    return request.post(`${BASE}/mappings`, data)
}

export function updateMapping(id, data) {
    return request.put(`${BASE}/mappings/${id}`, data)
}

export function deleteMapping(id) {
    return request.delete(`${BASE}/mappings/${id}`)
}

/** 可选 ERP 实体：entityType = CUSTOMER / PRODUCT / SKU */
export function listMappingOptions(params) {
    return request.get(`${BASE}/mappings/options`, { params })
}

// ---------------- 同步记录 ----------------
export function pageSyncOrder(params) {
    return request.get(`${BASE}/orders`, { params })
}

export function getSyncOrder(id) {
    return request.get(`${BASE}/orders/${id}`)
}

export function retrySyncOrder(id) {
    return request.post(`${BASE}/orders/${id}/retry`)
}

export function ignoreSyncOrder(id) {
    return request.post(`${BASE}/orders/${id}/ignore`)
}

export function getSyncOverview() {
    return request.get(`${BASE}/overview`)
}

// ---------------- 事件记录 ----------------
export function pageEvent(params) {
    return request.get(`${BASE}/events`, { params })
}

export function getEvent(id) {
    return request.get(`${BASE}/events/${id}`)
}

export function retryEvent(id) {
    return request.post(`${BASE}/events/${id}/retry`)
}

// ---------------- 每日对账 ----------------
export function runReconcile(date) {
    return request.post(`${BASE}/reconcile`, null, { params: { date } })
}

export function pageReconcileRuns(params) {
    return request.get(`${BASE}/reconcile/runs`, { params })
}

export function getReconcileRun(id) {
    return request.get(`${BASE}/reconcile/runs/${id}`)
}
