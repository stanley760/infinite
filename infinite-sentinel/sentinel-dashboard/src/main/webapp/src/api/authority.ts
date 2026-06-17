import { request } from './request';
import type { ApiResult, AuthorityRuleEntity } from '@/types/api';

/** 查询授权规则 */
export function queryMachineRules(app: string, ip: string, port: number) {
  return request.get<ApiResult<AuthorityRuleEntity[]>>('/authority/rules', {
    params: { app, ip, port },
  });
}

/** 新增授权规则 */
export function addNewRule(entity: AuthorityRuleEntity) {
  return request.post<ApiResult<AuthorityRuleEntity>>('/authority/rule', entity);
}

/** 保存授权规则 */
export function saveRule(entity: AuthorityRuleEntity) {
  return request.put<ApiResult<AuthorityRuleEntity>>(`/authority/rule/${entity.id}`, entity);
}

/** 删除授权规则 */
export function deleteRule(id: number) {
  return request.delete<ApiResult<number>>(`/authority/rule/${id}`);
}
