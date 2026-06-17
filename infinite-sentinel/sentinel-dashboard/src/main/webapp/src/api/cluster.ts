import { request } from './request';
import type {
  ApiResult,
  ClusterUniversalState,
  ClusterAssignResult,
  ClusterConfigRequest,
  ClusterAssignRequest,
  SingleServerAssignRequest,
} from '@/types/api';

/** 获取单机集群通用状态 */
export function fetchClusterUniversalStateSingle(app: string, ip: string, port: number) {
  return request.get<ApiResult<ClusterUniversalState>>('/cluster/state_single', {
    params: { app, ip, port },
  });
}

/** 获取应用集群通用状态 */
export function fetchClusterUniversalStateOfApp(app: string) {
  return request.get<ApiResult<ClusterUniversalState[]>>(`/cluster/state/${app}`);
}

/** 获取应用集群 Server 状态 */
export function fetchClusterServerStateOfApp(app: string) {
  return request.get<ApiResult<any[]>>(`/cluster/server_state/${app}`);
}

/** 获取应用集群 Client 状态 */
export function fetchClusterClientStateOfApp(app: string) {
  return request.get<ApiResult<any[]>>(`/cluster/client_state/${app}`);
}

/** 修改集群配置 */
export function modifyClusterConfig(config: ClusterConfigRequest) {
  return request.post<ApiResult<boolean>>('/cluster/config/modify_single', config);
}

/** 全量分配集群映射 */
export function applyClusterFullAssignOfApp(app: string, data: ClusterAssignRequest) {
  return request.post<ApiResult<ClusterAssignResult>>(`/cluster/assign/all_server/${app}`, data);
}

/** 单 Server 分配 */
export function applyClusterSingleServerAssignOfApp(app: string, data: SingleServerAssignRequest) {
  return request.post<ApiResult<ClusterAssignResult>>(`/cluster/assign/single_server/${app}`, data);
}

/** 批量解绑 Server */
export function applyClusterServerBatchUnbind(app: string, machineSet: string[]) {
  return request.post<ApiResult<ClusterAssignResult>>(`/cluster/assign/unbind_server/${app}`, machineSet);
}
