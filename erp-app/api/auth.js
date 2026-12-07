import {request} from '@/utils/request.js'
// 登录
export const login = (data) => {
  return request('/api/auth/login', data, 'POST', false)
}

// 注册
export const register = (data) => {
	return request('/api/auth/register', data, 'POST', false)
}
