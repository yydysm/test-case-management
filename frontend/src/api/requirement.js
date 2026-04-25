import request from '@/utils/request'

/** 获取需求列表（分页） */
export const getRequirementListApi = (params) => request.get('/requirements', { params })

/** 获取需求详情 */
export const getRequirementDetailApi = (id) => request.get(`/requirements/${id}`)

/** 创建需求 */
export const createRequirementApi = (data) => request.post('/requirements', data)

/** 更新需求 */
export const updateRequirementApi = (id, data) => request.put(`/requirements/${id}`, data)

/** 删除需求 */
export const deleteRequirementApi = (id) => request.delete(`/requirements/${id}`)

/** 获取需求关联用例 */
export const getRequirementCasesApi = (id) => request.get(`/requirements/${id}/cases`)

/** 绑定需求与用例 */
export const bindRequirementCasesApi = (id, caseIds) =>
  request.post(`/requirements/${id}/cases`, { caseIds })

/** 解绑需求与用例 */
export const unbindRequirementCaseApi = (id, caseId) =>
  request.delete(`/requirements/${id}/cases/${caseId}`)

/** 获取需求追溯详情 */
export const getRequirementTraceabilityApi = (id) => request.get(`/requirements/${id}/traceability`)
