import request from '@/utils/request'

/** 获取测试计划列表 */
export const getPlanListApi = (params) => request.get('/test-plans', { params })

/** 获取测试计划详情 */
export const getPlanDetailApi = (id) => request.get(`/test-plans/${id}`)

/** 新建测试计划 */
export const createPlanApi = (data) => request.post('/test-plans', data)

/** 更新测试计划 */
export const updatePlanApi = (id, data) => request.put(`/test-plans/${id}`, data)

/** 删除测试计划 */
export const deletePlanApi = (id) => request.delete(`/test-plans/${id}`)

/** 更新计划状态 */
export const updatePlanStatusApi = (id, status) => request.patch(`/test-plans/${id}/status`, { status })

/** 查询计划关联用例 */
export const getPlanCasesApi = (id) => request.get(`/test-plans/${id}/cases`)

/** 添加计划用例 */
export const addPlanCaseApi = (id, data) => request.post(`/test-plans/${id}/cases`, data)

/** 移除计划用例 */
export const removePlanCaseApi = (id, caseId) => request.delete(`/test-plans/${id}/cases/${caseId}`)

/** 查询用例历史版本 */
export const getCaseHistoryApi = (caseId) => request.get(`/test-cases/${caseId}/history`)

/** 查询用例关联缺陷 */
export const getDefectsByCaseApi = (caseId) => request.get(`/defects/by-case/${caseId}`)
