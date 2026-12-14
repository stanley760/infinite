import type { TenantInfo } from '@/types/api';

const STORAGE_KEY = 'infinite-admin-tenant';

let current: TenantInfo | null = read();

function read(): TenantInfo | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as TenantInfo;
    return typeof parsed?.id === 'number' ? parsed : null;
  } catch {
    return null;
  }
}

/**
 * 当前租户（本地镜像）。
 *
 * 登录 / 注册等匿名请求必须在发出时带上 tenant-id，而租户识别是异步的；
 * 这里从 localStorage 同步读出上次识别的租户，保证页面刷新后的首批请求也带租户。
 * 登录态请求的租户以令牌为准，网关会覆盖请求头。
 */
export function getTenant(): TenantInfo | null {
  return current;
}

export function getTenantId(): number | null {
  return current?.id ?? null;
}

export function saveTenant(tenant: TenantInfo): void {
  current = tenant;
  localStorage.setItem(STORAGE_KEY, JSON.stringify(tenant));
}

export function clearTenant(): void {
  current = null;
  localStorage.removeItem(STORAGE_KEY);
}
