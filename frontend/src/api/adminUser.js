import request from '@/utils/request'

export const getAdminUserListApi = (params) => request.get('/admin/users', { params })

export const getAdminRoleListApi = () => request.get('/admin/users/roles')

export const createAdminUserApi = (data) => request.post('/admin/users', data)

export const deleteAdminUserApi = (id) => request.delete(`/admin/users/${id}`)
