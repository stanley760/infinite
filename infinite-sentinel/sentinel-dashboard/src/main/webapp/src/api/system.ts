import { request } from './request';
import type { ApiResult, SystemRule } from '@/types/api';

/** 查询系统规则 */
export function queryMachineRules(app: string, ip: string, port: number) {
  return request.get<ApiResult<SystemRule[]>>('/system/rules.json', {
    params: { app, ip, port },
  });
}

/** 新增系统规则 */
export function newRule(rule: SystemRule) {
  const params: Record<string, any> = {
    app: rule.app,
    ip: rule.ip,
    port: rule.port,
  };
  if (rule.grade === 0) params.highestSystemLoad = rule.highestSystemLoad;
  else if (rule.grade === 1) params.avgRt = rule.avgRt;
  else if (rule.grade === 2) params.maxThread = rule.maxThread;
  else if (rule.grade === 3) params.qps = rule.qps;
  else if (rule.grade === 4) params.highestCpuUsage = rule.highestCpuUsage;

  return request.get<ApiResult<SystemRule>>('/system/new.json', { params });
}

/** 保存系统规则 */
export function saveRule(rule: SystemRule) {
  const params: Record<string, any> = { id: rule.id };
  if (rule.grade === 0) params.highestSystemLoad = rule.highestSystemLoad;
  else if (rule.grade === 1) params.avgRt = rule.avgRt;
  else if (rule.grade === 2) params.maxThread = rule.maxThread;
  else if (rule.grade === 3) params.qps = rule.qps;
  else if (rule.grade === 4) params.highestCpuUsage = rule.highestCpuUsage;

  return request.get<ApiResult<SystemRule>>('/system/save.json', { params });
}

/** 删除系统规则 */
export function deleteRule(id: number, app: string) {
  return request.get<ApiResult<number>>('/system/delete.json', {
    params: { id, app },
  });
}
