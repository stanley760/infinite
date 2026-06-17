import { request } from './request';
import type { ApiResult, MetricPageResult, MetricEntity } from '@/types/api';

/** 查询 Top 资源监控数据 */
export function queryTopResourceMetric(params: {
  app: string;
  pageIndex: number;
  pageSize: number;
  desc?: boolean;
  searchKey?: string;
}) {
  return request.get<ApiResult<MetricPageResult>>('/metric/queryTopResourceMetric.json', {
    params,
  });
}

/** 按应用和资源查询监控数据 */
export function queryByAppAndResource(params: {
  app?: string;
  ip?: string;
  port?: number;
  identity?: string;
  startTime?: number;
  endTime?: number;
}) {
  return request.get<ApiResult<MetricEntity[]>>('/metric/queryByAppAndResource.json', {
    params,
  });
}
