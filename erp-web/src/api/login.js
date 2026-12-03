import request from './request.js'

export function login(data) {
    return request.post('/api/auth/login', {
        account: data.username,
        password: data.password,
        platform: 'web',
    })
}
