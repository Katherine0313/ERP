// token 的存储 key 统一由 config.js 提供，避免两处定义不一致
import { TOKEN_KEY } from './config.js'

// 读取 token
export function getToken() {
	return uni.getStorageSync(TOKEN_KEY) || ''
}

// 保存 token
export function setToken(token) {
	uni.setStorageSync(TOKEN_KEY, token)
}

// 清除 token
export function clearToken() {
	uni.removeStorageSync(TOKEN_KEY)
}
