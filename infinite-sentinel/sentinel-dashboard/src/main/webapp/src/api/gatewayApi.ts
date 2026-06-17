import { request } from './request';
import type { ApiResult, GatewayApiDefinition } from '@/types/api';

/** 查询 API 分组列表 */
export function queryApis(app: string, ip: string, port: number) {
  return request.get<ApiResult<GatewayApiDefinition[]>>('/gateway/api/list.json', {
    params: { app, ip, port },
  });
}

/** 新增 API 分组 */
export function newApi(api: GatewayApiDefinition) {
  return request.post<ApiResult<GatewayApiDefinition>>('/gateway/api/new.json', api);
}

/** 保存 API 分组 */
export function saveApi(api: GatewayApiDefinition) {
  return request.post<ApiResult<GatewayApiDefinition>>('/gateway/api/save.json', api);
}

/** 删除 API 分组 */
export function deleteApi(id: number, app: string) {
  return request.post<ApiResult<null>>('/gateway/api/delete.json', null, {
    params: { id, app },
  });
}
