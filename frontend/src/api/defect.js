import request from '@/utils/request'

/** 获取缺陷列表（分页） */
export const getDefectListApi = (params) => request.get('/defects', { params })

/** 获取缺陷详情 */
export const getDefectDetailApi = (id) => request.get(`/defects/${id}`)

/** 创建缺陷 */
export const createDefectApi = (data) => request.post('/defects', data)

/** 更新缺陷 */
export const updateDefectApi = (id, data) => request.put(`/defects/${id}`, data)

/** 删除缺陷 */
export const deleteDefectApi = (id) => request.delete(`/defects/${id}`)

/** 更新缺陷状态 */
export const updateDefectStatusApi = (id, status) =>
  request.patch(`/defects/${id}/status`, { status })

/** 获取某个用例关联的缺陷列表 */
export const getDefectsByCaseApi = (caseId) => request.get(`/defects/by-case/${caseId}`)

/** 获取某个缺陷关联的用例列表 */
export const getDefectCasesApi = (id) => request.get(`/defects/${id}/cases`)
