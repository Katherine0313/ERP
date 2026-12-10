import { getToken } from './token.js'

// 权限串由后端在登录时写入 JWT，这里只做本地解析，避免每个按钮都请求接口。
// 超级管理员的权限集合为 ['*:*:*']，代表全部权限。

let cache = { token: null, permissions: [] }

/** 解析 JWT payload；解析失败返回 null */
function parsePayload(token) {
    try {
        const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
        const padded = base64.padEnd(Math.ceil(base64.length / 4) * 4, '=')
        return JSON.parse(atob(padded))
    } catch (e) {
        return null
    }
}

/** 当前登录用户的权限串集合 */
export function getPermissions() {
    const token = getToken()
    if (!token) return []
    if (cache.token === token) return cache.permissions
    const payload = parsePayload(token)
    const permissions = Array.isArray(payload?.permissions) ? payload.permissions : []
    cache = { token, permissions }
    return permissions
}

/** 是否拥有某个权限串；传空表示不校验 */
export function hasPerm(perm) {
    if (!perm) return true
    const permissions = getPermissions()
    return permissions.includes('*:*:*') || permissions.includes(perm)
}

/** v-perm 指令：无权限时直接移除元素 */
export const permDirective = {
    mounted(el, binding) {
        const value = typeof binding.value === 'string' ? binding.value : binding.value?.value
        if (value && !hasPerm(value)) {
            el.parentNode?.removeChild(el)
        }
    },
}
