import { request } from './request';
import type { ApiResult, DegradeRule } from '@/types/api';

/** 查询降级规则 */
export function queryMachineRules(app: string, ip: string, port: number) {
  return request.get<ApiResult<DegradeRule[]>>('/degrade/rules.json', {
    params: { app, ip, port },
  });
}

/** 新增降级规则 */
export function newRule(rule: DegradeRule) {
  return request.post<ApiResult<DegradeRule>>('/degrade/rule', rule);
}

/** 保存降级规则 */
export function saveRule(rule: DegradeRule) {
  return request.put<ApiResult<DegradeRule>>(`/degrade/rule/${rule.id}`, {
    id: rule.id,
    resource: rule.resource,
    limitApp: rule.limitApp,
    grade: rule.grade,
    count: rule.count,
    timeWindow: rule.timeWindow,
    statIntervalMs: rule.statIntervalMs,
    minRequestAmount: rule.minRequestAmount,
    slowRatioThreshold: rule.slowRatioThreshold,
  });
}

/** 删除降级规则 */
export function deleteRule(id: number) {
  return request.delete<ApiResult<number>>(`/degrade/rule/${id}`);
}
