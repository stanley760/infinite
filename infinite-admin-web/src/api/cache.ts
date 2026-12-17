import { request } from './request';
import type {
  CacheInstanceDetail,
  CacheInstanceItem,
  CacheInstancePageQuery,
  CacheKeyBrowseQuery,
  CacheKeyPage,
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
