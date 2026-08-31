import { request } from './request';
import type { CaptchaResp } from '@/types/api';

/** 生成滑块验证码（scene: login/register） */
export function getCaptcha(scene: 'login' | 'register' = 'login') {
  return request.get<CaptchaResp>(
    `/admin-api/system/captcha/get?scene=${scene}&type=SLIDER`,
    { skipAuth: true },
  );
}
