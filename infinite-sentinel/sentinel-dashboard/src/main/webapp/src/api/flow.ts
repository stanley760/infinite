import { request } from './request';
import type { ApiResult, FlowRule } from '@/types/api';

// ==================== V1 API ====================

/** V1: 查询流控规则 */
export function queryMachineRulesV1(app: string, ip: string, port: number) {
  return request.get<ApiResult<FlowRule[]>>('/v1/flow/rules', {
    params: { app, ip, port },
  });
}

/** V1: 新增流控规则 */
export function newRuleV1(rule: FlowRule) {
  return request.post<ApiResult<FlowRule>>('/v1/flow/rule', rule);
}

/** V1: 保存流控规则 */
export function saveRuleV1(rule: FlowRule) {
  return request.put<ApiResult<FlowRule>>('/v1/flow/save.json', null, {
    params: {
      id: rule.id,
      resource: rule.resource,
      limitApp: rule.limitApp,
      grade: rule.grade,
      count: rule.count,
      strategy: rule.strategy,
      refResource: rule.refResource,
      controlBehavior: rule.controlBehavior,
      warmUpPeriodSec: rule.warmUpPeriodSec,
      maxQueueingTimeMs: rule.maxQueueingTimeMs,
    },
  });
}

/** V1: 删除流控规则 */
export function deleteRuleV1(id: number, app: string) {
  return request.delete<ApiResult<number>>('/v1/flow/delete.json', {
    params: { id, app },
  });
}

// ==================== V2 API ====================

/** V2: 查询流控规则 */
export function queryMachineRulesV2(app: string, ip: string, port: number) {
  return request.get<ApiResult<FlowRule[]>>('/v2/flow/rules', {
    params: { app, ip, port },
  });
}

/** V2: 新增流控规则 */
export function newRuleV2(rule: FlowRule) {
  return request.post<ApiResult<FlowRule>>('/v2/flow/rule', rule);
}

/** V2: 保存流控规则 */
export function saveRuleV2(rule: FlowRule) {
  return request.put<ApiResult<FlowRule>>(`/v2/flow/rule/${rule.id}`, rule);
}

/** V2: 删除流控规则 */
export function deleteRuleV2(id: number) {
  return request.delete<ApiResult<number>>(`/v2/flow/rule/${id}`);
}
