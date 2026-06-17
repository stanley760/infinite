import { request } from './request';
import type { ApiResult, ParamFlowRuleEntity } from '@/types/api';

/** 查询热点参数规则 */
export function queryMachineRules(app: string, ip: string, port: number) {
  return request.get<ApiResult<ParamFlowRuleEntity[]>>('/paramFlow/rules', {
    params: { app, ip, port },
  });
}

/** 新增热点参数规则 */
export function addNewRule(entity: ParamFlowRuleEntity) {
  return request.post<ApiResult<ParamFlowRuleEntity>>('/paramFlow/rule', entity);
}

/** 保存热点参数规则 */
export function saveRule(entity: ParamFlowRuleEntity) {
  return request.put<ApiResult<ParamFlowRuleEntity>>(`/paramFlow/rule/${entity.id}`, entity);
}

/** 删除热点参数规则 */
export function deleteRule(id: number) {
  return request.delete<ApiResult<number>>(`/paramFlow/rule/${id}`);
}
