import request from '@/utils/request'

// 提交忘记密码申请（无需登录）
export function submitForgotPasswordApi(username) {
  return request.post('/password-reset/request', { username })
}

// 获取待处理申请列表（管理员）
export function getPendingResetRequestsApi() {
  return request.get('/password-reset/pending')
}

// 获取待处理申请数量（管理员，用于角标）
export function getPendingResetCountApi() {
  return request.get('/password-reset/pending/count')
}

// 管理员处理申请（重置密码为真实姓名拼音）
export function handleResetRequestApi(id) {
  return request.post(`/password-reset/${id}/handle`)
}
