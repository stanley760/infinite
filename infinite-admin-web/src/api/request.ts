import type { BaseResponse } from '@/types/api';
import { getToken, updateTokens, clearAuth } from '@/store/token';
import { getTenantId } from '@/store/tenantStorage';

const API_BASE = import.meta.env.VITE_API_BASE ?? '';

export class ApiError extends Error {
  code: number;
  constructor(code: number, msg: string) {
    super(msg);
    this.code = code;
    this.name = 'ApiError';
  }
}

type RequestConfig = {
  /** 跳过自动携带 Authorization（登录等白名单接口） */
  skipAuth?: boolean;
  /** 跳过 401 自动刷新重试（刷新接口自身） */
  skipRefresh?: boolean;
};

let unauthorizedHandler: (() => void) | null = null;

/** 注册 401（令牌失效且刷新失败）时的回调，由 AuthContext 注入跳转登录；传 null 注销 */
export function setUnauthorizedHandler(handler: (() => void) | null) {
  unauthorizedHandler = handler;
}

async function rawRequest<T>(
  method: string,
  url: string,
  body?: unknown,
  config: RequestConfig = {},
): Promise<T> {
  const fullUrl = API_BASE + url;
  const headers: Record<string, string> = { 'Content-Type': 'application/json' };
  // 租户标识：登录 / 注册等匿名请求靠它确定租户；登录态请求由网关按令牌覆盖
  const tenantId = getTenantId();
  if (tenantId !== null) {
    headers['tenant-id'] = String(tenantId);
  }
  const token = getToken();
  if (token?.accessToken && !config.skipAuth) {
    headers['Authorization'] = `Bearer ${token.accessToken}`;
  }

  let resp: Response;
  try {
    resp = await fetch(fullUrl, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(-1, '网络异常，无法连接服务器');
  }

  // 401：尝试用 refreshToken 换新令牌后重试一次
  if (resp.status === 401 && !config.skipRefresh && token?.refreshToken) {
    const refreshed = await tryRefreshToken();
    if (refreshed) {
      return rawRequest<T>(method, url, body, { ...config, skipRefresh: true });
    }
    clearAuth();
    unauthorizedHandler?.();
    throw new ApiError(401, '登录已过期，请重新登录');
  }

  let payload: unknown;
  try {
    payload = await resp.json();
  } catch {
    throw new ApiError(-2, `服务响应异常（HTTP ${resp.status}）`);
  }

  // 兼容后端少数直接返回裸 List 的接口（如菜单列表、岗位 simple-list）
  if (payload === null || typeof payload !== 'object' || Array.isArray(payload) || !('code' in (payload as Record<string, unknown>))) {
    return payload as T;
  }

  const base = payload as BaseResponse<T>;
  if (base.code !== 0) {
    throw new ApiError(base.code, base.msg || '请求失败');
  }
  return base.data;
}

let refreshPromise: Promise<boolean> | null = null;

async function tryRefreshToken(): Promise<boolean> {
  // 并发 401 时复用同一次刷新
  if (!refreshPromise) {
    refreshPromise = (async () => {
      try {
        const token = getToken();
        if (!token?.refreshToken) return false;
        const tenantId = getTenantId();
        const resp = await fetch(
          `${API_BASE}/admin-api/system/auth/refresh-token?refreshToken=${encodeURIComponent(token.refreshToken)}`,
          { method: 'POST', headers: tenantId === null ? {} : { 'tenant-id': String(tenantId) } },
        );
        const payload = (await resp.json()) as BaseResponse<{
          accessToken: string;
          refreshToken: string;
          expiresTime: number;
        }>;
        if (payload.code !== 0 || !payload.data?.accessToken) return false;
        updateTokens(payload.data);
        return true;
      } catch {
        return false;
      } finally {
        refreshPromise = null;
      }
    })();
  }
  return refreshPromise;
}

export const request = {
  get<T>(url: string, config?: RequestConfig) {
    return rawRequest<T>('GET', url, undefined, config);
  },
  post<T>(url: string, body?: unknown, config?: RequestConfig) {
    return rawRequest<T>('POST', url, body, config);
  },
  put<T>(url: string, body?: unknown, config?: RequestConfig) {
    return rawRequest<T>('PUT', url, body, config);
  },
  delete<T>(url: string, body?: unknown, config?: RequestConfig) {
    return rawRequest<T>('DELETE', url, body, config);
  },
};
