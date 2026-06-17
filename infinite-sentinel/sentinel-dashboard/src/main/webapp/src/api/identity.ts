import { request } from './request';
import type { ApiResult, ResourceDefinition } from '@/types/api';

/** 获取机器资源名列表 */
export function fetchIdentityOfMachine(ip: string, port: number, searchKey?: string) {
  return request.get<ApiResult<ResourceDefinition[]>>('/resource/machineResource.json', {
    params: { ip, port, searchKey },
  });
}

/** 获取集群节点列表 */
export function fetchClusterNodeOfMachine(ip: string, port: number, searchKey?: string) {
  return request.get<ApiResult<ResourceDefinition[]>>('/resource/machineResource.json', {
    params: { ip, port, type: 'cluster', searchKey },
  });
}
