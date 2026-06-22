import { get, post } from './request'

export interface ApiDefinition {
  id?: number
  app?: string
  apiName?: string
  predicateItems?: ApiPredicateItem[]
  ip?: string
  port?: number
}

export interface ApiPredicateItem {
  pattern?: string
  matchStrategy?: number
}

export const gatewayApiApi = {
  /** List gateway API definitions */
  list(app: string, ip: string, port: number | string) {
    return get<ApiDefinition[]>('/gateway/api/list.json', { app, ip, port: String(port) })
  },

  /** Create a new gateway API definition */
  create(rule: ApiDefinition) {
    return post<ApiDefinition>('/gateway/api/new.json', rule)
  },

  /** Save (update) a gateway API definition */
  save(rule: ApiDefinition) {
    return post<ApiDefinition>('/gateway/api/save.json', rule)
  },

  /** Delete a gateway API definition */
  delete(rule: ApiDefinition) {
    return post('/gateway/api/delete.json', null, { id: rule.id, app: rule.app })
  },
}
