import request from '../request.js'

const BASE = '/api/admin/system/dict'

/** 字典类型分页 */
export function pageDictType(params) {
    return request.get(`${BASE}/type/page`, { params })
}

/** 新增字典类型 */
export function addDictType(data) {
    return request.post(`${BASE}/type`, data)
}

/** 修改字典类型 */
export function updateDictType(id, data) {
    return request.put(`${BASE}/type/${id}`, data)
}

/** 删除字典类型（软删除） */
export function deleteDictType(id) {
    return request.delete(`${BASE}/type/${id}`)
}

/** 字典项列表（管理页） */
export function listDictData(dictType) {
    return request.get(`${BASE}/data/list`, { params: { dictType } })
}

/** 字典下拉项（业务页面用） */
export function getDictOptions(dictType) {
    return request.get(`${BASE}/options`, { params: { dictType } })
}

/** 新增字典项 */
export function addDictData(data) {
    return request.post(`${BASE}/data`, data)
}

/** 修改字典项 */
export function updateDictData(id, data) {
    return request.put(`${BASE}/data/${id}`, data)
}

/** 删除字典项（软删除） */
export function deleteDictData(id) {
    return request.delete(`${BASE}/data/${id}`)
}
