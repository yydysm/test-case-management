import request from '@/utils/request'

/** 获取测试用例列表（分页） */
export const getTestCaseListApi = (params) => request.get('/test-cases', { params })

/** 获取测试用例详情 */
export const getTestCaseDetailApi = (id) => request.get(`/test-cases/${id}`)

/** 新增测试用例 */
export const createTestCaseApi = (data) => request.post('/test-cases', data)

/** 更新测试用例 */
export const updateTestCaseApi = (id, data) => request.put(`/test-cases/${id}`, data)

/** 删除测试用例 */
export const deleteTestCaseApi = (id) => request.delete(`/test-cases/${id}`)

/** 批量删除 */
export const batchDeleteTestCaseApi = (ids) => request.delete('/test-cases/batch', { data: ids })

/** 复制用例 */
export const copyTestCaseApi = (id) => request.post(`/test-cases/${id}/copy`)

/** 查询用例历史版本 */
export const getTestCaseHistoryApi = (id) => request.get(`/test-cases/${id}/history`)

/** 导出 Excel */
export const exportTestCaseApi = (params) =>
  request.get('/test-cases/export', {
    params,
    responseType: 'blob',
  })

/** 导入 Excel */
export const importTestCaseApi = (projectId, file) => {
  const form = new FormData()
  form.append('projectId', projectId)
  form.append('file', file)
  return request.post('/test-cases/import', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}
