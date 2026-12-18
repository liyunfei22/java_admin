import request from './request'

/** 验证码：返回 { uuid, img(base64) } */
export const getCaptcha = () => request.get('/auth/captcha')

/** 登录：返回 { accessToken, refreshToken, expiresIn } */
export const login = (data) => request.post('/auth/login', data)

/** 登出 */
export const logout = () => request.post('/auth/logout')

/** 刷新：返回新双 token（旋转式） */
export const refresh = (refreshToken) => request.post('/auth/refresh', { refreshToken })