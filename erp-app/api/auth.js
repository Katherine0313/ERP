import { request } from '@/utils/request.js'

// 登录，请求体由页面组装：{ account, password, platform: 'app' }
export const login = data => request('/api/auth/login', data, 'POST', false)

// 注册，请求体由页面组装：{ phone, password, enterpriseName, name }
export const register = data => request('/api/auth/register', data, 'POST', false)
