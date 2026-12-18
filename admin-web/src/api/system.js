import request from './request'

/** 当前用户信息 + 角色 + 权限码 */
export const getMe = () => request.get('/system/user/me')

/** 动态路由（菜单树）+ 权限码 */
export const getRoutes = () => request.get('/system/user/me/routes')

/** 分页查用户 */
export const pageUsers = (params) => request.get('/system/user/page', { params })

/** 新增/修改/删除用户 */
export const createUser = (data) => request.post('/system/user', data)
export const updateUser = (data) => request.put('/system/user', data)
export const deleteUser = (id) => request.delete(`/system/user/${id}`)

/** 用户已绑定角色 / 分配角色（覆盖式） */
export const getUserRoleIds = (id) => request.get(`/system/user/${id}/roles`)
export const assignRoles = (id, roleIds) => request.put(`/system/user/${id}/roles`, { roleIds })

/** 分页查角色 */
export const pageRoles = (params) => request.get('/system/role/page', { params })
export const createRole = (data) => request.post('/system/role', data)
export const updateRole = (data) => request.put('/system/role', data)
export const deleteRole = (id) => request.delete(`/system/role/${id}`)

/** 菜单树 */
export const getMenuTree = () => request.get('/system/menu/tree')
export const createMenu = (data) => request.post('/system/menu', data)
export const updateMenu = (data) => request.put('/system/menu', data)
export const deleteMenu = (id) => request.delete(`/system/menu/${id}`)