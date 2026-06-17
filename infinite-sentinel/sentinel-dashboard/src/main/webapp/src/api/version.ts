import { request } from './request';
import type { ApiResult, VersionInfo } from '@/types/api';

/** 获取版本信息 */
export function version() {
  return request.get<ApiResult<VersionInfo>>('/version');
}
