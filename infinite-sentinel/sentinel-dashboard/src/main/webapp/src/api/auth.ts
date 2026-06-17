import { request } from './request';
import type { ApiResult, AuthUser } from '@/types/api';

/** 登录 */
export function login(username: string, password: string) {
  return request.post<ApiResult<AuthUser>>('/auth/login', null, {
    params: { username, password },
  });
}

/** 登出 */
export function logout() {
  return request.post<ApiResult<null>>('/auth/logout');
}

/** 检查登录状态 */
export function check() {
  return request.post<ApiResult<AuthUser>>('/auth/check');
}
