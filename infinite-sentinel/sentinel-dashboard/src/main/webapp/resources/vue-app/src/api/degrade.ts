import { get, post, put, del } from './request'

export interface DegradeRule {
  id?: number
  app?: string
  resource?: string
  limitApp?: string
  grade?: number
  count?: number
  timeWindow?: number
  minRequestAmount?: number
  slowRatioThreshold?: number
  statIntervalMs?: number
  ip?: string
  port?: number
}

export const degradeApi = {
  /** Query degrade rules */
  queryRules(app: string, ip: string, port: number | string) {
    return get<DegradeRule[]>('/degrade/rules.json', { app, ip, port: String(port) })
  },

  /** Create a new degrade rule */
  newRule(rule: DegradeRule) {
    return post<DegradeRule>('/degrade/rule', rule)
  },

  /** Update a degrade rule */
  saveRule(id: number, rule: DegradeRule) {
    return put<DegradeRule>(`/degrade/rule/${id}`, rule)
  },

  /** Delete a degrade rule */
  deleteRule(id: number) {
    return del(`/degrade/rule/${id}`)
  },
}
