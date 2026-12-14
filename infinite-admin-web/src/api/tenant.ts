import { request } from './request';
import type {
  PageParam,
  PageResult,
  TenantCreateReq,
  TenantItem,
  TenantPackageItem,
  TenantPackageReq,
  TenantPageQuery,
  TenantResolveResp,
  TenantUpdateReq,
} from '@/types/api';

const BASE = '/admin-api/system/tenant';

export interface TenantResolveParams {
  /** 企业代码 */
  code?: string;
  /** 访问域名（不含协议与端口） */
  domain?: string;
}

/**
 * 识别租户：域名优先，企业代码兜底。
 * 登录 / 注册之前调用，用于确定当前操作的是哪个企业。
 */
export function resolveTenant(params: TenantResolveParams) {
  const query = new URLSearchParams();
  if (params.code) query.set('code', params.code);
  if (params.domain) query.set('domain', params.domain);
  const search = query.toString();
  return request.get<TenantResolveResp>(`${BASE}/resolve${search ? `?${search}` : ''}`, {
    skipAuth: true,
    skipRefresh: true,
  });
}

// ==================== 租户管理（系统租户，按权限标识控制） ====================

const MANAGE_BASE = '/admin-api/system/tenant';
const PACKAGE_BASE = '/admin-api/system/tenant-package';

export function queryTenantPage(query: TenantPageQuery & PageParam) {
  return request.post<PageResult<TenantItem>>(`${MANAGE_BASE}/query/page`, query);
}

/** 创建租户；后端会在新租户下同时创建管理员账号 */
export function createTenant(data: TenantCreateReq) {
  return request.post<number>(MANAGE_BASE, data);
}

/** 更新租户；更换套餐后，后端会收回该租户超出新套餐的菜单 */
export function updateTenant(data: TenantUpdateReq) {
  return request.put<boolean>(MANAGE_BASE, data);
}

/** status: 0-停用 1-启用 */
export function updateTenantStatus(id: number, status: number) {
  return request.put<boolean>(`${MANAGE_BASE}/update-status`, { id, status });
}

export function deleteTenant(id: number) {
  return request.delete<boolean>(`${MANAGE_BASE}?id=${id}`);
}

export function queryPackageList() {
  return request.get<TenantPackageItem[]>(`${PACKAGE_BASE}/list`);
}

/** 保存套餐：不带 id 为创建，带 id 为更新 */
export function savePackage(data: TenantPackageReq) {
  return data.id ? request.put<number>(PACKAGE_BASE, data) : request.post<number>(PACKAGE_BASE, data);
}

export function deletePackage(id: number) {
  return request.delete<boolean>(`${PACKAGE_BASE}?id=${id}`);
}
