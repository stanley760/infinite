import { request } from './request';
import type { ApiResult, MachineInfo } from '@/types/api';

/** 获取应用下的机器列表 */
export function getAppMachines(app: string) {
  return request.get<ApiResult<MachineInfo[]>>(`/app/${app}/machines.json`);
}

/** 移除机器实例 */
export function removeAppMachine(app: string, ip: string, port: number) {
  return request.post<ApiResult<string>>(`/app/${app}/machine/remove.json`, null, {
    params: { ip, port },
  });
}
