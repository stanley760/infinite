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

// ==================== 租户识别 ====================

/** 登录页识别出的租户（仅展示信息） */
export interface TenantInfo {
  id: number;
  /** 企业代码 */
  code: string;
  name: string;
  /** 注册策略：0-开放注册 1-关闭注册 */
  registerType: number;
}

/** GET /system/tenant/resolve 响应 */
export interface TenantResolveResp {
  /** 租户功能是否开启；false 时登录 / 注册无需识别租户 */
  tenantEnabled: boolean;
  /** 识别出的租户；未识别到时为 null */
  tenant: TenantInfo | null;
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

// ==================== 租户管理（平台侧） ====================

export interface TenantItem {
  id: number;
  name: string;
  /** 企业代码 */
  code: string;
  /** 0-禁用 1-启用 */
  status: number;
  contactName: string;
  contactMobile?: string;
  packageId: number;
  /** 过期日期 YYYY-MM-DD */
  expireTime?: string;
  accountCount: number;
  /** 0-开放注册 1-关闭注册 */
  registerType: number;
  /** 系统内置租户：不能删除、停用或更换套餐 */
  systemTenant?: boolean;
  createTime?: string;
}

export interface TenantPageQuery extends Partial<PageParam> {
  name?: string;
  code?: string;
  status?: number;
}

export interface TenantCreateReq {
  code: string;
  name: string;
  contactName: string;
  contactMobile?: string;
  packageId: number;
  /** YYYY-MM-DD，不传默认一年 */
  expireTime?: string;
  accountCount: number;
  registerType: number;
  /** 随租户一起创建的管理员账号 */
  adminUsername: string;
  adminPassword: string;
  adminNickname?: string;
}

export type TenantUpdateReq = Omit<TenantCreateReq, 'code' | 'adminUsername' | 'adminPassword' | 'adminNickname'> & {
  id: number;
};

export interface TenantPackageItem {
  id: number;
  name: string;
  status: number;
  remark?: string;
  menuIds: number[];
}

export interface TenantPackageReq {
  id?: number;
  name: string;
  menuIds: number[];
  remark?: string;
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

// ==================== 缓存监控 ====================

export interface CacheInstanceItem {
  id: number;
  appName: string;
  instanceId: string;
  tenantId?: number;
  groupName: string;
  cacheName: string;
  cacheType: string;
  clientType?: string;
  keyPrefix?: string;
  expireMs?: number;
  status: number;
  lastHeartbeat?: string;
  createTime?: string;
}

export interface CacheInstancePageQuery extends Partial<PageParam> {
  appName?: string;
  cacheName?: string;
  cacheType?: string;
  status?: number;
}

export interface CacheStatItem {
  group?: string;
  cacheName: string;
  getHitCount: number;
  getMissCount: number;
  getExpireCount: number;
  getFailCount: number;
  putSuccessCount: number;
  putFailCount: number;
  removeSuccessCount: number;
  removeFailCount: number;
  loadSuccessCount: number;
  loadFailCount: number;
  avgGetTime: number;
  avgPutTime: number;
  avgRemoveTime: number;
  avgLoadTime: number;
  hitRate: number;
  qps: number;
  putTps: number;
}

export interface CacheMethodDeclare {
  method: string;
  keyExpression?: string;
  condition?: string;
  expireMs?: number;
  cacheType?: string;
  enabled?: boolean;
  cacheNullValue?: boolean;
}

export interface CacheInstanceDetail extends CacheInstanceItem {
  declareMethods: CacheMethodDeclare[];
  currentStats: CacheStatItem[];
}

export interface CacheStatHistoryQuery {
  appName: string;
  instanceId?: string;
  groupName?: string;
  cacheName: string;
  startTime: string;
  endTime: string;
}

export interface CacheStatHistoryPoint {
  instanceId: string;
  statStart: string;
  statEnd: string;
  hitRate: number;
  qps: number;
  putTps: number;
  avgGetTime: number;
  avgPutTime: number;
  getHitCount: number;
  getMissCount: number;
  getExpireCount: number;
  getFailCount: number;
  putSuccessCount: number;
  putFailCount: number;
}

export interface CacheKeyBrowseQuery {
  instanceId: number;
  pattern?: string;
  cursor?: string;
  limit?: number;
  local?: boolean;
}

export interface CacheKeyItem {
  key: string;
  ttlMillis?: number;
  sizeBytes?: number;
}

export interface CacheKeyPage {
  keys: CacheKeyItem[];
  nextCursor?: string;
  hasMore: boolean;
}

export interface CacheValuePreview {
  key: string;
  exists: boolean;
  previewable: boolean;
  valueJson?: string;
  message?: string;
  truncated: boolean;
  ttlMillis?: number;
  sizeBytes?: number;
}

/** 缓存参数覆盖（P2）：null 字段表示不覆盖 */
export interface CacheConfigOverride {
  group: string;
  cacheName: string;
  expireMs?: number;
  cacheNullValue?: boolean;
  penetrationProtect?: boolean;
  penetrationProtectTimeoutMs?: number;
  enabled?: boolean;
}

export interface CacheConfigUpdateReq {
  instanceId: number;
  expireMs?: number;
  cacheNullValue?: boolean;
  penetrationProtect?: boolean;
  penetrationProtectTimeoutMs?: number;
  enabled?: boolean;
}

/** 缓存命名空间审批（P3）：0待审批 1已批准 2已拒绝 3已禁用 */
export interface CacheNamespaceItem {
  id: number;
  appName: string;
  groupName: string;
  cacheName: string;
  status: number;
  applyReason?: string;
  approverId?: number;
  approveTime?: string;
  remark?: string;
  createTime?: string;
}
