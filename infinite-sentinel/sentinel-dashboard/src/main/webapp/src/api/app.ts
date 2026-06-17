import { request } from './request';
import type { ApiResult, AppInfo } from '@/types/api';

/** 获取应用列表 */
export function getApps() {
  return request.get<ApiResult<AppInfo[]>>('/app/briefinfos.json');
}
