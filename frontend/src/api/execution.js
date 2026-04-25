import request from '@/utils/request'

/** 获取执行记录列表 */
export const getExecutionListApi = (params) => request.get('/executions', { params })

/** 获取执行记录详情 */
export const getExecutionDetailApi = (id) => request.get(`/executions/${id}`)

/** 创建执行记录（兼容旧入口） */
export const createExecutionApi = (data) => request.post('/executions', data)

/** 更新执行记录（兼容旧入口） */
export const updateExecutionApi = (id, data) => request.put(`/executions/${id}`, data)

/** 获取测试计划执行工作台 */
export const getExecutionWorkbenchApi = (planId) => request.get(`/executions/plans/${planId}/workbench`)

/** 为测试计划生成待执行记录 */
export const generatePlanExecutionsApi = (planId, data = {}) =>
  request.post(`/executions/plans/${planId}/generate`, data)

/** 提交计划下某用例执行结果 */
export const submitPlanExecutionApi = (planId, data) =>
  request.post(`/executions/plans/${planId}/submit`, data)

/** 推送执行进度 */
export const pushExecutionProgressApi = (id, data) => request.post(`/executions/${id}/progress`, data)
