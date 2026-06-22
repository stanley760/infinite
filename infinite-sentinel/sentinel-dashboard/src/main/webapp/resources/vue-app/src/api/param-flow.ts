import { get, post, put, del } from './request'

export interface ParamFlowRule {
  id?: number
  app?: string
  resource?: string
  limitApp?: string
  grade?: number
  count?: number
  durationInSec?: number
  paramIdx?: number
  paramFlowItemList?: ParamFlowItem[]
  clusterMode?: boolean
  clusterConfig?: {
    fallbackToLocalWhenFail?: boolean
  }
  ip?: string
  port?: number
}

export interface ParamFlowItem {
  object?: string
  classType?: string
  count?: number
}

export const paramFlowApi = {
  /** Query param flow rules */
  queryRules(app: string, ip: string, port: number | string) {
    return get<ParamFlowRule[]>('/paramFlow/rules', { app, ip, port: String(port) })
  },

  /** Create a new param flow rule */
  newRule(rule: ParamFlowRule) {
    return post<ParamFlowRule>('/paramFlow/rule', rule)
  },

  /** Update a param flow rule */
  saveRule(id: number, rule: ParamFlowRule) {
    return put<ParamFlowRule>(`/paramFlow/rule/${id}`, rule)
  },

  /** Delete a param flow rule */
  deleteRule(id: number) {
    return del(`/paramFlow/rule/${id}`)
  },
}
