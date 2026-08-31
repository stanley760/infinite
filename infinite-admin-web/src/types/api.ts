/** infinite 后端统一响应格式（BaseResponse） */
export interface BaseResponse<T = unknown> {
  code: number;
  msg: string;
  data: T;
}

/** 通用分页返回（PageResult） */
export interface PageResult<T> {
  records: T[];
  pageNumber: number;
  pageSize: number;
  totalRow: number;
  totalPage: number;
}

/** 通用分页入参（PageParam） */
export interface PageParam {
  page: number;
  size: number;
}

// ==================== 认证 ====================

export interface AuthLoginReq {
  username: string;
  password: string;
  captchaKey?: string;
  captchaVerification?: string;
}

export interface AuthSmsLoginReq {
  mobile: string;
  code: string;
}

/**
 * 三方登录平台类型（与后端 SocialTypeEnum 对齐）
 * GITHUB=10 / GOOGLE=20 / DINGTALK=30 / LARK=40
 */
export type SocialType = 10 | 20 | 30 | 40;

export const SOCIAL_TYPE = {
  GITHUB: 10,
  GOOGLE: 20,
  DINGTALK: 30,
  LARK: 40,
} as const;

/** 三方授权回调后登录请求（POST /system/auth/social-login） */
export interface AuthSocialLoginReq {
  type: SocialType;
  /** 授权码（OAuth 授权码模式） */
  code: string;
  /** 防 CSRF state，由 /social-auth-url 下发 */
  state: string;
}

export interface AuthRegisterReq {
  username: string;
  password: string;
  nickname?: string;
  captchaKey?: string;
  captchaVerification?: string;
}

export interface AuthLoginResp {
  userId: number;
  accessToken: string;
  refreshToken: string;
  expiresTime: number;
}

export interface PermissionUserVO {
  id: number;
  username: string;
  nickname: string;
  avatar?: string;
  deptId?: number;
  email?: string;
}

export interface PermissionMenuVO {
  id: number;
  parentId: number;
  name: string;
  path?: string;
  component?: string;
  componentName?: string;
  icon?: string;
  visible?: boolean;
  keepAlive?: boolean;
  alwaysShow?: boolean;
  children?: PermissionMenuVO[];
}

export interface AuthPermissionInfo {
  user: PermissionUserVO;
  roles: string[];
  permissions: string[];
  menus: PermissionMenuVO[];
}

export interface CaptchaResp {
  captchaKey: string;
  backgroundImage: string;
  sliderImage: string;
  type: string;
}

// ==================== 用户 ====================

export type UserStatus = 0 | 1 | 2; // 0-禁用 1-启用 2-锁定

export interface UserPageQuery extends Partial<PageParam> {
  username?: string;
  nickName?: string;
  mobile?: string;
  status?: number;
  deptId?: number;
}

export interface UserItem {
  id: number;
  username: string;
  nickname: string;
  remark?: string;
  deptId?: number;
  postIds?: number[];
  email?: string;
  mobile?: string;
  sex?: number;
  avatar?: string;
  status: number;
  loginIp?: string;
  loginDate?: string;
  createTime?: string;
}

export interface UserCreateReq {
  username: string;
  password: string;
  nickName: string;
  sex?: number;
  email?: string;
  mobile?: string;
  remark?: string;
  deptId?: number;
  postIds?: number[];
}

export interface UserUpdateReq {
  userId?: number;
  nickName?: string;
  sex?: number;
  email?: string;
  mobile?: string;
  remark?: string;
  deptId?: number;
  postIds?: number[];
}

export interface UserPasswordChangeReq {
  userId?: number;
  oldPassword: string;
  newPassword: string;
}

// ==================== 角色 ====================

export interface RolePageQuery extends Partial<PageParam> {
  name?: string;
  code?: string;
  status?: number;
}

export interface RoleItem {
  id: number;
  name: string;
  code: string;
  sort: number;
  dataScope?: number;
  dataScopeDeptIds?: number[];
  status: number;
  type: number;
  remark?: string;
  createTime?: string;
}

export interface RoleCreateReq {
  code: string;
  name: string;
  sort?: number;
  type?: number;
  dataScope?: number;
  dataScopeDeptIds?: number[];
  remark?: string;
}

export interface RoleUpdateReq extends Partial<RoleCreateReq> {
  roleId?: number;
}

// ==================== 菜单 ====================

export interface MenuListQuery {
  name?: string;
  status?: number;
  type?: number;
}

export interface MenuItem {
  id: number;
  name: string;
  permission?: string;
  type: number; // 0-目录 1-菜单 2-按钮
  sort: number;
  parentId: number;
  path?: string;
  icon?: string;
  component?: string;
  componentName?: string;
  status: number;
  visible?: boolean;
  keepAlive?: boolean;
  alwaysShow?: boolean;
  createTime?: string;
  /** 子菜单（列表接口平铺返回时由前端组树） */
  children?: MenuItem[];
}

export interface MenuCreateReq {
  name: string;
  parentId: number;
  type: number;
  permission?: string;
  sort?: number;
  path?: string;
  icon?: string;
  component?: string;
  componentName?: string;
}

export interface MenuUpdateReq extends Partial<MenuCreateReq> {
  menuId?: number;
}

// ==================== 部门 ====================

export interface DeptListQuery {
  name?: string;
  status?: number;
}

export interface DeptItem {
  id: number;
  name: string;
  parentId: number;
  sort: number;
  leaderUserId?: number;
  phone?: string;
  email?: string;
  status: number;
  createTime?: string;
  /** 子部门（列表接口平铺返回时由前端组树） */
  children?: DeptItem[];
}

export interface DeptCreateReq {
  name: string;
  parentId: number;
  sort?: number;
  leaderUserId?: number;
  phone?: string;
  email?: string;
}

export interface DeptUpdateReq extends Partial<DeptCreateReq> {
  deptId?: number;
}

// ==================== 岗位 ====================

export interface PostPageQuery extends Partial<PageParam> {
  name?: string;
  code?: string;
  status?: number;
}

export interface PostItem {
  id: number;
  code: string;
  name: string;
  sort: number;
  status: number;
  remark?: string;
  createTime?: string;
}

export interface PostCreateReq {
  code: string;
  name: string;
  sort?: number;
  status?: number;
  remark?: string;
}

export interface PostUpdateReq extends Partial<PostCreateReq> {
  postId?: number;
}

// ==================== 简单选项 ====================

export interface SimpleItem {
  id: number;
  name: string;
  [key: string]: unknown;
}
