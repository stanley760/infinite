import { get, post } from './request'

export interface SystemRule {
  id?: number
  app?: string
  resource?: string
  limitApp?: string
  grade?: number
  highestSystemLoad?: number
  avgLoad?: number
  avgRt?: number
  maxThread?: number
  qps?: number
  highestCpuUsage?: number
  ip?: string
  port?: number
}

export const systemApi = {
  /** Query system rules */
  queryRules(app: string, ip: string, port: number | string) {
    return get<SystemRule[]>('/system/rules.json', { app, ip, port: String(port) })
  },

  /** Create a new system rule */
  newRule(rule: SystemRule) {
    return post<SystemRule>('/system/new.json', rule)
  },

  /** Save (update) a system rule */
  saveRule(rule: SystemRule) {
    return get<SystemRule>('/system/save.json', {
      id: rule.id,
      app: rule.app,
      grade: rule.grade,
      avgLoad: rule.avgLoad,
      avgRt: rule.avgRt,
      maxThread: rule.maxThread,
      qps: rule.qps,
    })
  },

  /** Delete a system rule */
  deleteRule(id: number) {
    return get('/system/delete.json', { id })
  },
}
