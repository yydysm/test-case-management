import request from '@/utils/request'

/** 获取项目列表 */
export const getProjectListApi = (params) => request.get('/projects', { params })

/** 获取项目详情 */
export const getProjectDetailApi = (id) => request.get(`/projects/${id}`)

/** 创建项目 */
export const createProjectApi = (data) => request.post('/projects', data)

/** 更新项目 */
export const updateProjectApi = (id, data) => request.put(`/projects/${id}`, data)

/** 删除项目 */
export const deleteProjectApi = (id) => request.delete(`/projects/${id}`)

/** 获取项目成员列表 */
export const getProjectMembersApi = (id) => request.get(`/projects/${id}/members`)

/** 获取可选成员 */
export const getProjectMemberCandidatesApi = (id) => request.get(`/projects/${id}/member-candidates`)

/** 添加项目成员 */
export const addProjectMemberApi = (id, data) => request.post(`/projects/${id}/members`, data)

/** 移除项目成员 */
export const removeProjectMemberApi = (id, userId) => request.delete(`/projects/${id}/members/${userId}`)
