import { get, post } from './request'

export interface GatewayFlowRule {
  id?: number
  app?: string
  resource?: string
  resourceMode?: number
  grade?: number
  count?: number
  intervalSec?: number
  controlBehavior?: number
  burst?: number
  maxQueueingTimeoutMs?: number
  paramFlowItem?: GatewayParamFlowItem
  ip?: string
  port?: number
}

export interface GatewayParamFlowItem {
  parseStrategy?: number
  fieldName?: string
  pattern?: string
  matchStrategy?: number
}

export const gatewayFlowApi = {
  /** List gateway flow rules */
  list(app: string, ip: string, port: number | string) {
    return get<GatewayFlowRule[]>('/gateway/flow/list.json', { app, ip, port: String(port) })
  },

  /** Create a new gateway flow rule */
  create(rule: GatewayFlowRule) {
    return post<GatewayFlowRule>('/gateway/flow/new.json', rule)
  },

  /** Save (update) a gateway flow rule */
  save(rule: GatewayFlowRule) {
    return post<GatewayFlowRule>('/gateway/flow/save.json', rule)
  },

  /** Delete a gateway flow rule */
  delete(rule: GatewayFlowRule) {
    return post('/gateway/flow/delete.json', null, { id: rule.id, app: rule.app })
  },
}
