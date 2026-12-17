import { request } from './request';
import type {
  CacheConfigOverride,
  CacheConfigUpdateReq,
  CacheInstanceDetail,
  CacheInstanceItem,
  CacheInstancePageQuery,
  CacheKeyBrowseQuery,
  CacheKeyPage,
  CacheNamespaceItem,
  CacheStatHistoryPoint,
  CacheStatHistoryQuery,
  CacheValuePreview,
  PageResult,
} from '@/types/api';

const BASE = '/admin-api/system/cache/query';

/** 分页查询缓存实例 */
export function queryCacheInstancePage(query: CacheInstancePageQuery) {
  return request.post<PageResult<CacheInstanceItem>>(`${BASE}/instance/page`, query);
}

/** 有缓存的应用列表（下拉选项） */
export function queryCacheApps() {
  return request.get<string[]>(`${BASE}/apps`);
}

/** 实例详情（实时代理到目标节点） */
export function queryCacheInstanceDetail(id: number) {
  return request.get<CacheInstanceDetail>(`${BASE}/instance/${id}/detail`);
}

/** 指标历史曲线 */
export function queryCacheStatHistory(query: CacheStatHistoryQuery) {
  return request.post<CacheStatHistoryPoint[]>(`${BASE}/stat/history`, query);
}

/** key 只读浏览（SCAN 分页） */
export function browseCacheKeys(query: CacheKeyBrowseQuery) {
  return request.post<CacheKeyPage>(`${BASE}/keys/browse`, query);
}

/** 值预览（后端已脱敏 + 审计） */
export function previewCacheValue(instanceId: number, key: string) {
  return request.post<CacheValuePreview>(`${BASE}/keys/preview`, { instanceId, key });
}

/** 查询应用的参数覆盖清单（P2） */
export function queryCacheOverrides(appName: string) {
  return request.get<CacheConfigOverride[]>(
    `/admin-api/system/cache/config/list?appName=${encodeURIComponent(appName)}`,
  );
}

/** 更新参数覆盖（需 system::cache:update） */
export function updateCacheConfig(data: CacheConfigUpdateReq) {
  return request.post<boolean>('/admin-api/system/cache/config/update', data);
}

/** 重置参数覆盖为基线（需 system::cache:update） */
export function resetCacheConfig(instanceId: number) {
  return request.post<boolean>('/admin-api/system/cache/config/reset', { instanceId });
}

const GOV_BASE = '/admin-api/system/cache/governance';

/** 命名空间审批清单（P3，appName 可选） */
export function queryCacheNamespaces(appName?: string) {
  const qs = appName ? `?appName=${encodeURIComponent(appName)}` : '';
  return request.get<CacheNamespaceItem[]>(`${GOV_BASE}/namespaces${qs}`);
}

/** 查询应用治理模式 */
export function queryCacheGovernanceMode(appName: string) {
  return request.get<string>(`${GOV_BASE}/mode?appName=${encodeURIComponent(appName)}`);
}

/** 批准命名空间（需 system::cache:approve） */
export function approveCacheNamespace(id: number) {
  return request.post<boolean>(`${GOV_BASE}/approve`, { id });
}

/** 拒绝命名空间（需理由 + system::cache:approve） */
export function rejectCacheNamespace(id: number, remark: string) {
  return request.post<boolean>(`${GOV_BASE}/reject`, { id, remark });
}

/** 禁用命名空间（需 system::cache:approve） */
export function disableCacheNamespace(id: number) {
  return request.post<boolean>(`${GOV_BASE}/disable`, { id });
}

/** 启用命名空间（需 system::cache:approve） */
export function enableCacheNamespace(id: number) {
  return request.post<boolean>(`${GOV_BASE}/enable`, { id });
}

/** 切换应用治理模式（需 system::cache:approve） */
export function setCacheGovernanceMode(appName: string, mode: string) {
  return request.post<boolean>(`${GOV_BASE}/mode`, { appName, mode });
}
