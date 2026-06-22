import { get, post } from './request'

// ===== Cluster Assign API =====

export interface ClusterAssignMap {
  machineId: string
  ip: string
  port: number
  mode: number
}

export const clusterAssignApi = {
  /** Assign all servers for an app */
  assignAll(app: string, clusterMap: ClusterAssignMap[]) {
    return post(`/cluster/assign/all_server/${app}`, clusterMap)
  },

  /** Assign a single server for an app */
  assignSingle(app: string, clusterMap: ClusterAssignMap[]) {
    return post(`/cluster/assign/single_server/${app}`, clusterMap)
  },

  /** Unbind server for an app */
  unbind(app: string, machineIds: string[]) {
    return post(`/cluster/assign/unbind_server/${app}`, machineIds)
  },
}

// ===== Cluster Config API =====

export interface ClusterClientConfig {
  serverHost: string
  serverPort: number
  requestTimeout: number
}

export interface ServerTransportConfig {
  port: number
  idleSeconds: number
}

export interface ServerFlowConfig {
  maxAllowedQps: number
  intervalMs: number
  sampleCount: number
}

export interface ClusterModifyRequest {
  app: string
  ip: string
  port: number
  mode: number
  clientConfig?: ClusterClientConfig
  serverConfig?: {
    transport: ServerTransportConfig
    flow: ServerFlowConfig
  }
}

export interface ClusterStateVO {
  mode: number
  clientConfig?: ClusterClientConfig
  serverConfig?: {
    transport: ServerTransportConfig
    flow: ServerFlowConfig
  }
}

export interface ClusterUniversalStatePairVO {
  ip: string
  port: number
  commandPort: number
  state: ClusterStateVO
}

export interface ClusterServerStateVO {
  app: string
  ip: string
  port: number
  serverTransport: ServerTransportConfig
  flow: ServerFlowConfig
  connection: ConnectionGroupVO[]
}

export interface ConnectionGroupVO {
  namespace: string
  machineCount: number
  connectedCount: number
  connections: ConnectionDescriptorVO[]
}

export interface ConnectionDescriptorVO {
  address: string
  host: string
  port: number
}

export interface ClusterClientStateVO {
  clientConfig: ClusterClientConfig
}

export const clusterConfigApi = {
  /** Modify single cluster config */
  modifySingle(request: ClusterModifyRequest) {
    return post('/cluster/config/modify_single', request)
  },

  /** Get single cluster state */
  getStateSingle(app: string, ip: string, port: number | string) {
    return get<ClusterUniversalStatePairVO>('/cluster/state_single', {
      app,
      ip,
      port: String(port),
    })
  },

  /** Get server state for an app */
  getServerState(app: string) {
    return get<ClusterServerStateVO[]>(`/cluster/server_state/${app}`)
  },

  /** Get client state for an app */
  getClientState(app: string) {
    return get<ClusterClientStateVO[]>(`/cluster/client_state/${app}`)
  },

  /** Get full cluster state for an app */
  getState(app: string) {
    return get<ClusterUniversalStatePairVO[]>(`/cluster/state/${app}`)
  },
}
