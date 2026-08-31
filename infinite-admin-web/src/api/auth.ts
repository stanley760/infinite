import { request } from './request';
import type {
  AuthLoginReq,
  AuthLoginResp,
  AuthPermissionInfo,
  AuthRegisterReq,
  AuthSmsLoginReq,
  AuthSocialLoginReq,
  SocialType,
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

/**
 * 获取第三方平台授权链接（含 state 防 CSRF）。
 * 拿到链接后整页跳转，用户在平台侧完成授权后会带着 code/state 回跳前端回调页。
 */
export function socialAuthUrl(type: SocialType) {
  return request.get<string>(`${BASE}/social-auth-url?type=${type}`, { skipAuth: true });
}

/**
 * 三方授权回调登录：回调页用 URL 中的 code + state 换取本系统登录态。
 */
export function socialLogin(data: AuthSocialLoginReq) {
  return request.post<AuthLoginResp>(`${BASE}/social-login`, data, { skipAuth: true });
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
