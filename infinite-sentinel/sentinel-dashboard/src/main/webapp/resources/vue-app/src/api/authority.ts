import { get, post, put, del } from './request'

export interface AuthorityRule {
  id?: number
  app?: string
  resource?: string
  limitApp?: string
  strategy?: number
  ip?: string
  port?: number
}

export const authorityApi = {
  /** Query authority rules */
  queryRules(app: string, ip: string, port: number | string) {
    return get<AuthorityRule[]>('/authority/rules', { app, ip, port: String(port) })
  },

  /** Create a new authority rule */
  newRule(rule: AuthorityRule) {
    return post<AuthorityRule>('/authority/rule', rule)
  },

  /** Update an authority rule */
  saveRule(id: number, rule: AuthorityRule) {
    return put<AuthorityRule>(`/authority/rule/${id}`, rule)
  },

  /** Delete an authority rule */
  deleteRule(id: number) {
    return del(`/authority/rule/${id}`)
  },
}
