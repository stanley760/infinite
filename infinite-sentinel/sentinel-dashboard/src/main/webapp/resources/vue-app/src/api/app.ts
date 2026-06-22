import { get, post } from './request'

export interface AppInfo {
  app: string
  appType: number
  machines: MachineInfo[]
  healthyCount?: number
  isGateway?: boolean
  shown?: boolean
  active?: boolean
}

export interface MachineInfo {
  app: string
  ip: string
  port: number
  hostname?: string
  healthy: boolean
  lastHeartbeat?: number
  version?: string
}

export const appApi = {
  /** Get all app names */
  getNames() {
    return get<string[]>('/app/names.json')
  },

  /** Get brief info for all apps */
  getBriefInfos() {
    return get<AppInfo[]>('/app/briefinfos.json')
  },

  /** Get machines for a specific app */
  getMachines(app: string) {
    return get<MachineInfo[]>(`/app/${app}/machines.json`)
  },

  /** Remove a machine from an app */
  removeMachine(app: string, ip: string, port: number) {
    return post(`/app/${app}/machine/remove.json`, null, { ip, port })
  },
}
