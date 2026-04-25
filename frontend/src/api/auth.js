import request from '@/utils/request'

/** 登录 */
export const loginApi = (data) => request.post('/auth/login', data)

/** 退出登录 */
export const logoutApi = () => request.post('/auth/logout')

/** 获取当前用户信息 */
export const getUserInfoApi = () => request.get('/auth/info')

/** 修改密码 */
export const updatePasswordApi = (data) => request.put('/auth/password', data)
