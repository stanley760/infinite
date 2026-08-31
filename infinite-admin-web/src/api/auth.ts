import { request } from './request';
import type {
  AuthLoginReq,
  AuthLoginResp,
  AuthPermissionInfo,
  AuthRegisterReq,
  AuthSmsLoginReq,
} from '@/types/api';

const BASE = '/admin-api/system/auth';

/** 账号密码登录（含滑块验证码） */
export function login(data: AuthLoginReq) {
  return request.post<AuthLoginResp>(`${BASE}/login`, data, { skipAuth: true });
}

/** 短信登录 */
export function smsLogin(data: AuthSmsLoginReq) {
  return request.post<AuthLoginResp>(`${BASE}/sms-login`, data, { skipAuth: true });
}

/** 注册 */
export function register(data: AuthRegisterReq) {
  return request.post<AuthLoginResp>(`${BASE}/register`, data, { skipAuth: true });
}

/** 注销 */
export function logout() {
  const body = undefined;
  return request.post<boolean>(`${BASE}/logout`, body, { skipAuth: true, skipRefresh: true });
}

/** 获取当前用户权限信息（用户资料 + 角色 + 权限 + 菜单树） */
export function getPermissionInfo() {
  return request.get<AuthPermissionInfo>(`${BASE}/get-permission-info`);
}
