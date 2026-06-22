import { get } from './request'

export interface ResourceTreeNode {
  id: number
  parentId: number
  resourceId: string
  threadNum: number
  passQps: number
  blockQps: number
  successQps: number
  exceptionQps: number
  rt: number
  timestamp: number
}

export const identityApi = {
  /** Query machine resources (tree structure) */
  queryResource(ip: string, port: number | string, searchKey?: string) {
    return get<ResourceTreeNode[]>('/resource/machineResource.json', {
      ip,
      port: String(port),
      searchKey,
    })
  },
}
