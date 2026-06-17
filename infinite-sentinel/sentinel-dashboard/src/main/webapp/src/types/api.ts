/** 通用 API 响应结构（对等后端 Result<T>） */
export interface ApiResult<T = any> {
  success?: boolean;
  code: number;
  msg?: string;
  data: T;
}

/** 判断 API 响应是否成功 */
export function isApiSuccess(result: ApiResult): boolean {
  return result.code === 0 || result.success === true;
}

/** 分页查询参数 */
export interface PageQuery {
  app: string;
  ip: string;
  port: string | number;
}

/** 流控规则 */
export interface FlowRule {
  id?: number;
  app?: string;
  ip?: string;
  port?: number;
  resource: string;
  limitApp: string;
  grade: number; // 0=线程数, 1=QPS
  count: number;
  strategy: number; // 0=直接, 1=关联, 2=链路
  refResource?: string;
  controlBehavior: number; // 0=快速失败, 1=Warm Up, 2=排队等待
  warmUpPeriodSec?: number;
  maxQueueingTimeMs?: number;
  clusterMode: boolean;
  clusterConfig?: {
    thresholdType: number; // 0=集群均摊, 1=集群总体
    fallbackToLocalWhenFail: boolean;
  };
}

/** 降级规则 */
export interface DegradeRule {
  id?: number;
  app?: string;
  ip?: string;
  port?: number;
  resource: string;
  limitApp: string;
  grade: number; // 0=慢调用比例, 1=异常比例, 2=异常数
  count: number;
  timeWindow: number;
  minRequestAmount: number;
  slowRatioThreshold?: number;
  statIntervalMs?: number;
}

/** 系统规则 */
export interface SystemRule {
  id?: number;
  app?: string;
  ip?: string;
  port?: number;
  grade?: number; // 0=LOAD, 1=RT, 2=线程数, 3=QPS, 4=CPU使用率
  highestSystemLoad?: number;
  highestCpuUsage?: number;
  avgRt?: number;
  maxThread?: number;
  qps?: number;
}

/** 授权规则实体（含嵌套 rule） */
export interface AuthorityRuleEntity {
  id?: number;
  app?: string;
  ip?: string;
  port?: number;
  rule: AuthorityRule;
}

export interface AuthorityRule {
  resource: string;
  limitApp: string;
  strategy: number; // 0=白名单, 1=黑名单
}

/** 热点参数规则实体（含嵌套 rule） */
export interface ParamFlowRuleEntity {
  id?: number;
  app?: string;
  ip?: string;
  port?: number;
  rule: ParamFlowRule;
}

export interface ParamFlowRule {
  resource: string;
  grade: number; // 1=QPS
  paramIdx: number;
  count: number;
  durationInSec: number;
  clusterMode: boolean;
  clusterConfig?: {
    thresholdType: number;
    fallbackToLocalWhenFail: boolean;
  };
  paramFlowItemList?: ParamFlowItem[];
  limitApp?: string;
  controlBehavior?: number;
  burstCount?: number;
  maxQueueingTimeMs?: number;
}

export interface ParamFlowItem {
  object: string;
  classType: string;
  count: number;
}

/** 集群限流 - 通用状态 */
export interface ClusterUniversalState {
  ip: string;
  commandPort: number;
  mode: number; // 0=Client, 1=Server
  stateInfo?: {
    mode: number;
  };
  server?: ClusterServerState;
  client?: ClusterClientState;
  state?: {
    stateInfo: {
      mode: number;
    };
    server?: ClusterServerState;
    client?: ClusterClientState;
  };
}

/** 集群限流 - Server 配置 */
export interface ClusterServerState {
  ip: string;
  port: number;
  namespaceSet?: string[];
  namespaceSetStr?: string;
  transport?: {
    port: number;
    idleSeconds?: number;
  };
  flow?: {
    maxAllowedQps: number;
  };
  requestLimitData?: Array<{
    namespace: string;
    currentQps: number;
    maxAllowedQps: number;
  }>;
  requestLimitDataStr?: string;
  connectedCount?: number;
  connectionSet?: Array<{ address: string; }>;
}

/** 集群限流 - Client 配置 */
export interface ClusterClientState {
  ip: string;
  commandPort: number;
  clientConfig?: {
    serverHost: string;
    serverPort: number;
    requestTimeout: number;
  };
}

/** 集群分配映射 */
export interface ClusterAssignMap {
  machineId: string;
  ip: string;
  port: number;
  clientSet: string[];
  namespaceSetStr?: string;
  belongToApp: boolean;
  maxAllowedQps?: number;
}

/** 集群推送结果 */
export interface ClusterAssignResult {
  failedServerSet: string[];
  failedClientSet: string[];
}

/** 集群配置修改请求 */
export interface ClusterConfigRequest {
  app: string;
  ip: string;
  port: number;
  mode: number;
  clientConfig?: {
    serverHost: string;
    serverPort: number;
    requestTimeout: number;
  };
  flowConfig?: {
    maxAllowedQps: number;
  };
  transportConfig?: {
    port: number;
    idleSeconds?: number;
  };
  namespaceSet?: string[];
}

/** 网关 API 分组 */
export interface GatewayApiDefinition {
  id?: number;
  app?: string;
  ip?: string;
  port?: number;
  apiName: string;
  predicateItems: GatewayApiPredicateItem[];
}

export interface GatewayApiPredicateItem {
  pattern: string;
  matchStrategy: number; // 0=精确, 1=前缀, 2=正则
}

/** 网关流控规则 */
export interface GatewayFlowRule {
  id?: number;
  app?: string;
  ip?: string;
  port?: number;
  resource: string;
  resourceMode: number; // 0=路由ID, 1=API分组
  grade: number; // 1=QPS
  count: number;
  interval?: number;
  intervalUnit?: number; // 0=秒, 1=分, 2=时, 3=天
  controlBehavior: number; // 0=快速失败, 2=排队等待
  burst?: number;
  maxQueueingTimeoutMs?: number;
  paramItem?: GatewayParamFlowItem;
}

export interface GatewayParamFlowItem {
  parseStrategy: number; // 0=IP, 1=Host, 2=Header, 3=URL参数, 4=Cookie
  fieldName?: string;
  pattern?: string;
  matchStrategy?: number;
}

/** 应用信息 */
export interface AppInfo {
  app: string;
  appType?: number; // 0=普通, 1/11/12=网关
  machines: MachineInfo[];
  shown?: boolean;
  active?: boolean;
  healthyCount?: number;
  isGateway?: boolean;
}

/** 机器实例 */
export interface MachineInfo {
  app: string;
  ip: string;
  port: number;
  hostname?: string;
  heartbeatVersion?: number;
  lastHeartbeat?: number;
  healthy: boolean;
  version?: string;
  commandPort?: number;
}

/** 实时监控数据 */
export interface MetricEntity {
  id?: number;
  app: string;
  resource: string;
  timestamp: number;
  passQps: number;
  blockQps: number;
  successQps: number;
  exceptionQps: number;
  exception?: number;
  rt: number;
  count: number;
}

/** 监控分页结果 */
export interface MetricPageResult {
  metric: Record<string, MetricEntity[]>;
  totalPage: number;
  pageSize: number;
  totalCount: number;
}

/** 资源名 */
export interface ResourceDefinition {
  app: string;
  ip: string;
  port: number;
  resource: string;
  parent?: string;
  type?: number;
}

/** 认证用户 */
export interface AuthUser {
  username: string;
  nickname?: string;
}

/** 版本信息 */
export interface VersionInfo {
  version: string;
}

/** 集群分配请求 */
export interface ClusterAssignRequest {
  clusterMap: ClusterAssignMap | ClusterAssignMap[];
  remainingList: string[];
}

/** 单 Server 分配请求 */
export interface SingleServerAssignRequest {
  clusterMap: ClusterAssignMap;
  remainingList: string[];
}
