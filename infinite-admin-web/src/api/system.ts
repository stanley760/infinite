import { request } from './request';
import type {
  DeptCreateReq,
  DeptItem,
  DeptListQuery,
  DeptUpdateReq,
  MenuItem,
  MenuCreateReq,
  MenuListQuery,
  MenuUpdateReq,
  PageParam,
  PageResult,
  PostCreateReq,
  PostItem,
  PostPageQuery,
  PostUpdateReq,
  RoleCreateReq,
  RoleItem,
  RolePageQuery,
  RoleUpdateReq,
  SimpleItem,
  UserCreateReq,
  UserItem,
  UserPageQuery,
  UserPasswordChangeReq,
  UserUpdateReq,
} from '@/types/api';

// ==================== 用户管理 ====================

export function queryUserPage(query: UserPageQuery & PageParam) {
  return request.post<PageResult<UserItem>>('/admin-api/system/users/query/page', query);
}

export function queryUserDetail(userId: number) {
  return request.get<UserItem>(`/admin-api/system/users/query/${userId}`);
}

export function createUser(data: UserCreateReq) {
  return request.post<number>('/admin-api/system/users', data);
}

export function updateUser(userId: number, data: UserUpdateReq) {
  return request.put<boolean>(`/admin-api/system/users/${userId}`, data);
}

export function deleteUser(userId: number) {
  return request.delete<boolean>(`/admin-api/system/users/${userId}`);
}

export function deleteUsers(userIds: number[]) {
  return request.delete<boolean>('/admin-api/system/users/batch', userIds);
}

export function changePassword(userId: number, data: UserPasswordChangeReq) {
  return request.put<boolean>(`/admin-api/system/users/${userId}/password`, data);
}

export function resetPassword(userId: number, newPassword: string) {
  return request.put<boolean>(
    `/admin-api/system/users/${userId}/password/reset?newPassword=${encodeURIComponent(newPassword)}`,
  );
}

/** 踢用户下线：该用户所有设备的登录态立即失效 */
export function kickUser(userId: number) {
  return request.put<boolean>(`/admin-api/system/users/${userId}/kick`);
}

/** operation: 0-禁用 1-启用 2-锁定 3-解锁 */
export function changeUserStatus(userId: number, operation: 0 | 1 | 2 | 3) {
  return request.put<boolean>(`/admin-api/system/users/${userId}/status`, { operation });
}

// ==================== 角色管理 ====================

export function queryRolePage(query: RolePageQuery & PageParam) {
  return request.post<PageResult<RoleItem>>('/admin-api/system/roles/query/page', query);
}

export function queryRoleDetail(roleId: number) {
  return request.get<RoleItem>(`/admin-api/system/roles/query/${roleId}`);
}

export function queryRoleSimpleList() {
  return request.get<SimpleItem[]>('/admin-api/system/roles/query/simple-list');
}

export function createRole(data: RoleCreateReq) {
  return request.post<number>('/admin-api/system/roles', data);
}

export function updateRole(roleId: number, data: RoleUpdateReq) {
  return request.put<boolean>(`/admin-api/system/roles/${roleId}`, data);
}

export function deleteRole(roleId: number) {
  return request.delete<boolean>(`/admin-api/system/roles/${roleId}`);
}

export function deleteRoles(roleIds: number[]) {
  return request.delete<boolean>('/admin-api/system/roles/batch', roleIds);
}

// ==================== 菜单管理 ====================

export function queryMenuList(query: MenuListQuery = {}) {
  const params = new URLSearchParams(
    Object.entries(query).filter(([, v]) => v !== undefined && v !== '') as [string, string][],
  );
  const qs = params.toString();
  // 注意：该接口直接返回裸 List<MenuResponse>（无 BaseResponse 包装），request 层已做兼容
  return request.get<MenuItem[]>(`/admin-api/system/menus/query/list${qs ? `?${qs}` : ''}`);
}

export function queryMenuDetail(menuId: number) {
  return request.get<MenuItem>(`/admin-api/system/menus/query/${menuId}`);
}

export function queryMenuSimpleList() {
  return request.get<SimpleItem[]>('/admin-api/system/menus/query/simple-list');
}

export function createMenu(data: MenuCreateReq) {
  return request.post<number>('/admin-api/system/menus', data);
}

export function updateMenu(menuId: number, data: MenuUpdateReq) {
  return request.put<boolean>(`/admin-api/system/menus/${menuId}`, data);
}

export function deleteMenu(menuId: number) {
  return request.delete<boolean>(`/admin-api/system/menus/${menuId}`);
}

// ==================== 部门管理 ====================

export function queryDeptList(query: DeptListQuery = {}) {
  const params = new URLSearchParams(
    Object.entries(query).filter(([, v]) => v !== undefined && v !== '') as [string, string][],
  );
  const qs = params.toString();
  return request.get<DeptItem[]>(`/admin-api/system/depts/list${qs ? `?${qs}` : ''}`);
}

/** 删除部门（后端语义：POST /depts/batch?ids=，单/批均走此接口） */
export function deleteDept(deptIds: number[]) {
  return request.post<boolean>(`/admin-api/system/depts/batch?ids=${deptIds.join(',')}`);
}

export function queryDeptDetail(deptId: number) {
  return request.get<DeptItem>(`/admin-api/system/depts/${deptId}`);
}

export function queryDeptSimpleList() {
  return request.get<SimpleItem[]>('/admin-api/system/depts/simple-list');
}

export function createDept(data: DeptCreateReq) {
  return request.post<number>('/admin-api/system/depts', data);
}

export function updateDept(deptId: number, data: DeptUpdateReq) {
  return request.put<boolean>(`/admin-api/system/depts/${deptId}`, data);
}

// ==================== 岗位管理 ====================

export function queryPostPage(query: PostPageQuery & PageParam) {
  return request.post<PageResult<PostItem>>('/admin-api/system/posts/query/page', query);
}

export function queryPostDetail(postId: number) {
  return request.get<PostItem>(`/admin-api/system/posts/query/${postId}`);
}

export function queryPostSimpleList() {
  return request.get<SimpleItem[]>('/admin-api/system/posts/query/simple-list');
}

export function createPost(data: PostCreateReq) {
  return request.post<number>('/admin-api/system/posts', data);
}

export function updatePost(postId: number, data: PostUpdateReq) {
  return request.put<boolean>(`/admin-api/system/posts/${postId}`, data);
}

export function deletePost(postId: number) {
  return request.delete<boolean>(`/admin-api/system/posts/${postId}`);
}

export function deletePosts(postIds: number[]) {
  return request.delete<boolean>('/admin-api/system/posts/batch', postIds);
}

// ==================== 权限分配 ====================

export function queryRoleMenus(roleId: number) {
  return request.get<number[]>(`/admin-api/system/permissions/query/role-menus?roleId=${roleId}`);
}

export function queryUserRoles(userId: number) {
  return request.get<number[]>(`/admin-api/system/permissions/query/user-roles?userId=${userId}`);
}

export function assignRoleMenus(roleId: number, menuIds: number[]) {
  return request.post<boolean>('/admin-api/system/permissions/assign-role-menu', { roleId, menuIds });
}

export function assignUserRoles(userId: number, roleIds: number[]) {
  return request.post<boolean>('/admin-api/system/permissions/assign-user-role', { userId, roleIds });
}
