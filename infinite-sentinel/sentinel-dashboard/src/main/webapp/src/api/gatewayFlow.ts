import { request } from './request';
import type { ApiResult, GatewayFlowRule } from '@/types/api';

/** 查询网关流控规则 */
export function queryRules(app: string, ip: string, port: number) {
  return request.get<ApiResult<GatewayFlowRule[]>>('/gateway/flow/list.json', {
    params: { app, ip, port },
  });
}

/** 新增网关流控规则 */
export function newRule(rule: GatewayFlowRule) {
  return request.post<ApiResult<GatewayFlowRule>>('/gateway/flow/new.json', rule);
}

/** 保存网关流控规则 */
export function saveRule(rule: GatewayFlowRule) {
  return request.post<ApiResult<GatewayFlowRule>>('/gateway/flow/save.json', rule);
}

/** 删除网关流控规则 */
export function deleteRule(id: number, app: string) {
  return request.post<ApiResult<null>>('/gateway/flow/delete.json', null, {
    params: { id, app },
  });
}
