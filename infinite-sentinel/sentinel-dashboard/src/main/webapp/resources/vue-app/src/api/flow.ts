import { get, post, put, del } from './request'

// ===== Flow V1 API =====

export interface FlowRule {
  id?: number
  app?: string
  resource?: string
  limitApp?: string
  grade?: number
  count?: number
  strategy?: number
  refResource?: string
  controlBehavior?: number
  warmUpPeriodSec?: number
  maxQueueingTimeMs?: number
  clusterMode?: boolean
  clusterConfig?: {
    thresholdType?: number
    fallbackToLocalWhenFail?: boolean
  }
  ip?: string
  port?: number
}

export const flowApiV1 = {
  /** Query flow rules for a specific machine */
  queryRules(app: string, ip: string, port: number | string) {
    return get<FlowRule[]>('/v1/flow/rules', { app, ip, port: String(port) })
  },

  /** Create a new flow rule */
  newRule(rule: FlowRule) {
    return post<FlowRule>('/v1/flow/rule', rule)
  },

  /** Save (update) a flow rule */
  saveRule(rule: FlowRule) {
    return put<FlowRule>('/v1/flow/save.json', null, {
      id: rule.id,
      resource: rule.resource,
      limitApp: rule.limitApp,
      grade: rule.grade,
      count: rule.count,
      strategy: rule.strategy,
      refResource: rule.refResource,
      controlBehavior: rule.controlBehavior,
      warmUpPeriodSec: rule.warmUpPeriodSec,
      maxQueueingTimeMs: rule.maxQueueingTimeMs,
    })
  },

  /** Delete a flow rule */
  deleteRule(rule: FlowRule) {
    return del('/v1/flow/delete.json', { id: rule.id, app: rule.app })
  },
}

// ===== Flow V2 API =====

export const flowApiV2 = {
  /** Query flow rules for a specific machine */
  queryRules(app: string, ip: string, port: number | string) {
    return get<FlowRule[]>('/v2/flow/rules', { app, ip, port: String(port) })
  },

  /** Create a new flow rule */
  newRule(rule: FlowRule) {
    return post<FlowRule>('/v2/flow/rule', rule)
  },

  /** Update a flow rule */
  saveRule(id: number, rule: FlowRule) {
    return put<FlowRule>(`/v2/flow/rule/${id}`, rule)
  },

  /** Delete a flow rule */
  deleteRule(id: number) {
    return del(`/v2/flow/rule/${id}`)
  },
}
