# Infinite Gateway

基于 Spring Cloud Gateway (WebFlux) 构建的微服务网关，集成 Nacos 动态路由、Sentinel 限流熔断、链路追踪、Grafana Loki 日志采集等能力。

## 功能概览

| 功能 | 说明 |
|------|------|
| **动态路由** | 基于 Nacos 配置中心，路由规则热加载，无需重启 |
| **路由管理 API** | REST 接口增删改查路由定义 |
| **Sentinel 限流熔断** | Nacos 规则热加载，自定义 429 响应 |
| **CORS 跨域** | 全局跨域 + 响应头去重 |
| **白名单** | Ant 风格 URL 匹配，Nacos 动态刷新 |
| **链路追踪** | OpenTelemetry traceId 透传，MDC 集成 |
| **JSON 日志** | LogstashEncoder 输出 JSON，适配 Grafana Loki |
| **Jackson 统一序列化** | LocalDateTime → 时间戳，Long → Number，WebFlux 编解码统一 |
| **灰度发布** | 规则引擎 + 全链路灰度：header/白名单/权重决策，x-gray-version 透传下游接力（详见第 9 节） |
| **Prometheus 监控** | Actuator + Micrometer 指标暴露 |

## 项目结构

```
infinite-gateway
├── config/
│   ├── DynamicRouteConfig.java       # Nacos 动态路由加载 + 监听
│   ├── GatewayJacksonConfiguration.java  # Jackson 序列化统一配置
│   ├── GatewaySentinelConfig.java    # Sentinel BlockHandler 注册
│   ├── IgnoreProperties.java         # 白名单配置属性
│   ├── RouteProperties.java          # 动态路由配置属性
│   └── SentinelEagerInitConfig.java  # Sentinel 急切初始化
├── context/
│   └── DynamicRouterRefresh.java     # 路由定义增删改 + 刷新事件发布
├── controller/
│   └── RouteController.java          # 路由管理 REST API
├── exception/
│   ├── GatewayGlobalException.java   # Sentinel 限流/熔断响应处理
│   └── GlobalExceptionHandler.java   # 全局异常处理（404、超时等）
├── filter/
│   ├── CorsFilter.java              # 全局 CORS 跨域
│   ├── CorsDeduplicateHeaderFilter.java  # CORS 响应头去重
│   ├── ReactiveTraceContextFilter.java   # Reactive 链路追踪 traceId
│   └── WhiteUrlFilter.java          # 白名单放行过滤器
├── loadbalancer/
│   ├── GrayLoadBalancer.java        # 灰度负载均衡器（version + tag + 权重随机）
│   └── GrayReactiveLoadBalancerClientFilter.java  # 灰度路由全局过滤器
└── service/
    └── RouteManageService.java       # 路由管理业务层
```

## 快速开始

### 环境依赖

| 组件 | 版本 | 说明 |
|------|------|------|
| JDK | 17+ | — |
| Nacos | 2.4+ | 注册中心 + 配置中心 |
| Sentinel Dashboard | 1.8.8 | 限流规则管理（可选） |

### 启动

```bash
# 1. 确保 Nacos 已启动
# 2. 在 Nacos 中创建必要的配置（见下方 Nacos 配置章节）
# 3. 启动 Gateway
mvn spring-boot:run -pl infinite-gateway
```

Gateway 默认端口 **9000**，启动后访问 `http://localhost:9000`。

---

## 功能详解

### 1. 动态路由

路由定义存储在 Nacos 配置中心，支持热加载和变更监听，修改配置后网关自动更新路由，无需重启。

**Nacos 配置**：

| 字段 | 值 |
|------|-----|
| Data ID | `gateway-routes` |
| Group | `DEFAULT_GROUP` |
| 命名空间 | 与环境对应（dev/test/prod） |
| 格式 | JSON |

**路由定义示例**：

```json
[
  {
    "id": "infinite-system",
    "uri": "lb://infinite-system",
    "predicates": [
      { "name": "Path", "args": { "pattern": "/system/**" } }
    ],
    "filters": [
      { "name": "StripPrefix", "args": { "parts": "1" } }
    ],
    "order": 0
  }
]
```

**字段说明**：

| 字段 | 说明 |
|------|------|
| `id` | 路由唯一标识 |
| `uri` | `lb://服务名` 表示负载均衡，后跟 Nacos 注册的服务名 |
| `predicates` | 断言（Path / Host / Method 等） |
| `filters` | 过滤器（StripPrefix / AddRequestHeader 等） |
| `order` | 优先级，数字越小越优先 |

**配置参数**（`gateway.route.*`）：

```yaml
gateway:
  route:
    nacos-data-id: gateway-routes    # Nacos Data ID
    nacos-group: DEFAULT_GROUP        # Nacos Group
    timeout: 5000                     # 配置读取超时（ms）
    max-routes: 1000                  # 路由数量上限
    enable-validation: true           # 是否启用路由校验
    enable-cache: true                # 是否启用缓存
```

#### 路由管理 API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/gateway/routes` | 查询所有路由 |
| GET | `/gateway/routes/{id}` | 查询单条路由 |
| POST | `/gateway/routes` | 新增路由 |
| PUT | `/gateway/routes/{id}` | 更新路由 |
| DELETE | `/gateway/routes/{id}` | 删除路由 |
| GET | `/gateway/routes/status` | 路由状态（数量、更新时间） |
| GET | `/gateway/routes/config` | 当前路由配置参数 |

---

### 2. Sentinel 限流熔断

集成 `spring-cloud-alibaba-sentinel-gateway`，支持 Nacos 规则热加载。

**启动行为**：
- `SentinelEagerInitConfig` 在容器启动时立即初始化 Sentinel，使 Dashboard 能及时发现 Gateway
- `GatewayGlobalException` 处理所有限流/熔断请求，返回统一 JSON 响应

**限流响应格式**：

```json
// 限流触发
{ "code": 429, "msg": "系统繁忙，请稍后再试", "data": "触发限流" }

// 熔断触发
{ "code": 429, "msg": "系统繁忙，请稍后再试", "data": "触发降级" }
```

#### 限流规则配置（Nacos）

**路由级别限流**（Data ID: `infinite-gateway-gw-flow-rules`，Group: `SENTINEL_GROUP`）：

```json
[
  {
    "resource": "infinite-system",
    "resourceMode": 0,
    "grade": 1,
    "count": 100,
    "intervalSec": 1,
    "burst": 20,
    "controlBehavior": 0
  }
]
```

| 字段 | 说明 |
|------|------|
| `resource` | 路由 ID（resourceMode=0）或 API 分组名（resourceMode=1） |
| `grade` | 1=QPS 限流，0=并发线程数限流 |
| `count` | 阈值 |
| `controlBehavior` | 0=直接拒绝，1=排队等待 |

**API 分组限流**（Data ID: `infinite-gateway-gw-api-rules`，Group: `SENTINEL_GROUP`）：

```json
[
  {
    "apiName": "user-api",
    "predicateItems": [
      { "pattern": "/system/user/**", "matchStrategy": 1 }
    ]
  }
]
```

---

### 3. CORS 跨域

由两个过滤器协作完成：

| 过滤器 | 职责 | 执行时机 |
|--------|------|---------|
| `CorsFilter` (WebFilter) | 添加 CORS 响应头 | 请求阶段 |
| `CorsDeduplicateHeaderFilter` (GlobalFilter) | 去重重复的 CORS 头 | 响应写回阶段 |

**为什么需要去重**：Gateway 和下游服务都可能添加 CORS 头，浏览器遇到重复的 `Access-Control-Allow-Origin` 会拒绝跨域请求。

---

### 4. 白名单

`WhiteUrlFilter` 根据 `security.ignore.white-url` 配置匹配请求，匹配成功的请求在 exchange 属性中标记 `whiteListPassed = true`，后续认证过滤器据此跳过认证。

**Nacos 配置**（`infinite-gateway-dev.yaml`）：

```yaml
security:
  ignore:
    white-url:
      - /auth/login
      - /auth/register
      - /captcha/**
      - /doc.html
      - /webjars/**
      - /v3/api-docs/**
```

**认证过滤器对接**：

```java
// 在认证过滤器中检查白名单标记
if (Boolean.TRUE.equals(exchange.getAttribute(WhiteUrlFilter.WHITE_LIST_PASSED))) {
    return chain.filter(exchange);  // 白名单放行
}
// 正常认证逻辑...
```

配合 `@RefreshScope`，修改 Nacos 配置后白名单即时生效。

---

### 5. 链路追踪

`ReactiveTraceContextFilter` 为每个请求生成/透传 traceId：

1. 优先从请求头 `X-Trace-Id` 获取上游传递的 traceId
2. 否则从 OpenTelemetry 获取当前 Span 的 traceId
3. 兜底生成 UUID 作为 traceId
4. 写入 MDC，logback 自动输出到每条日志
5. 设置响应头 `X-Trace-Id`，方便前端/下游获取

**日志中的 traceId**（控制台）：
```
2026-06-21 10:47:55.600 INFO abc123def456 [main] i.a.GatewayApplication - Started
```

**日志中的 traceId**（文件 JSON）：
```json
{"@timestamp":"...","message":"Started","level":"INFO","traceId":"abc123def456","app":"infinite-gateway"}
```

---

### 6. 日志配置

日志配置位于 `infinite-common` 模块的 `logback-spring.xml`，所有微服务共享。

| 输出目标 | 格式 | 用途 |
|---------|------|------|
| **CONSOLE** | 彩色可读格式 | 开发调试 |
| **FILE** | JSON (LogstashEncoder) | Promtail 采集 → Loki |
| **ERROR_FILE** | JSON (LogstashEncoder) | 错误日志单独存储，方便告警 |

**JSON 日志 Loki 标签字段**：

| 字段 | 来源 | Loki 用途 |
|------|------|----------|
| `app` | `spring.application.name` | 按服务过滤 |
| `profile` | `spring.profiles.active` | 按环境过滤 |
| `level` | 日志级别 | 按级别过滤 |
| `traceId` | MDC | 全链路追踪 |
| `hostname` | 环境变量 | 按主机过滤 |

**环境差异化配置**：

| 环境 | 控制台 | 文件 | io.adana 日志级别 |
|------|--------|------|------------------|
| dev | ✅ | ✅ | DEBUG |
| test | ✅ | ✅ | INFO |
| prod | ❌ | ✅ | WARN |

**自定义日志路径**：

```bash
# 通过环境变量覆盖
export LOG_PATH=/var/log/infinite
export LOG_MAX_HISTORY=60
export LOG_MAX_FILE_SIZE=200MB
```

---

### 7. Jackson 统一序列化

`GatewayJacksonConfiguration` 确保 Gateway (WebFlux) 的 Jackson 序列化行为与其他微服务一致：

| 类型 | 序列化 | 反序列化 |
|------|--------|---------|
| `LocalDateTime` | → 毫秒时间戳 | ← 毫秒时间戳 |
| `LocalDate` | → `yyyy-MM-dd` | ← `yyyy-MM-dd` |
| `LocalTime` | → `HH:mm:ss` | ← `HH:mm:ss` |
| `Long` | → Number（避免 JS 精度丢失） | — |

通过 `CodecCustomizer` 统一 WebFlux 的请求/响应编解码器，确保 `ServerWebExchange` 中的 JSON 处理与全局 `ObjectMapper` 一致。

---

### 8. 全局异常处理

两个处理器分工协作：

| 处理器 | 触发场景 | 响应 |
|--------|---------|------|
| `GatewayGlobalException` | Sentinel 限流/熔断 | `429 {"code":429, "msg":"系统繁忙"}` |
| `GlobalExceptionHandler` | 404、超时、内部错误等 | `BaseResponse JSON + 正确的 HTTP 状态码` |

---

### 9. 灰度发布

路由 URI 使用 `grayLb://` 启用灰度负载均衡：版本决策由 Nacos 灰度规则引擎驱动（显式 header / 白名单 / 比例权重），决策版本通过 `x-gray-version` 请求头透传到下游，配合 web/rpc starter 实现全链路灰度。

#### 9.1 能力总览

| 能力 | 机制 | 生效位置 |
|------|------|---------|
| 版本灰度（显式） | 请求头 `version` 匹配实例 `metadata[version]` | Gateway |
| 比例灰度 | Nacos 规则 `versions` 权重随机 | Gateway（规则引擎） |
| 白名单灰度 | Nacos 规则 `forceRules` 按请求头固定版本 | Gateway（规则引擎） |
| 严格回退 | 规则 `fallback=STRICT`，无匹配实例拒绝请求 | Gateway |
| 全链路灰度 | `x-gray-version` 请求头 → `GrayContextHolder` → Dubbo attachment | web/rpc starter |
| Dubbo 灰度 | `infiniteGray` LoadBalance 按 `gray-version` 参数匹配 provider | rpc starter |
| 观测 | 指标 `gateway_gray_requests_total` + 响应头回显 + `/gateway/gray/rules` | Gateway |

#### 9.2 规则配置（Nacos）

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `infinite.gray.enabled` | `true` | 是否启用灰度规则引擎（false 时退回仅 header 驱动行为） |
| `infinite.gray.dataId` | `infinite-gateway-gray-rules` | 灰度规则 Data ID |
| `infinite.gray.group` | `DEFAULT_GROUP` | 灰度规则 Group |

规则内容为 JSON 数组，每条规则对应一个服务：

```json
[
  {
    "serviceId": "infinite-system",
    "enabled": true,
    "fallback": "STRICT",
    "versions": [
      { "version": "v1", "weight": 90 },
      { "version": "v2", "weight": 10 }
    ],
    "forceRules": [
      { "headerName": "x-user-id", "headerValues": ["1", "2"], "version": "v2" }
    ]
  }
]
```

字段说明：

| 字段 | 说明 |
|------|------|
| `serviceId` | 服务名，需与路由 `grayLb://` 的 host 一致 |
| `enabled` | 是否启用该服务规则；`false` 时退回仅 header 驱动行为 |
| `fallback` | 无匹配实例时的回退策略：`ALL`（默认，回退全量实例）/ `STRICT`（拒绝请求，返回 404/503） |
| `versions` | 版本权重列表，按权重随机分流，版本匹配实例 `metadata[version]` |
| `versions[].version` | 目标版本 |
| `versions[].weight` | 流量权重（非负整数，相对值） |
| `forceRules` | 强制规则列表，请求头命中即固定版本（白名单场景） |
| `forceRules[].headerName` | 请求头名（如 `x-user-id`） |
| `forceRules[].headerValues` | 命中值集合（精确匹配） |
| `forceRules[].version` | 命中后路由到的版本 |

**加载与容错行为**：

- 规则变更通过 Nacos 发布热更新，秒级生效，无需重启网关
- 单条规则非法时仅丢弃该条并记录告警日志：缺 `serviceId`、`version` 为空或重复、`weight` 为负、`versions` 权重总和为 0
- JSON 解析失败（语法错误或结构不符，如整体非数组、`weight` 非数字）时保留旧规则，不会误清空
- 发布空内容或空数组即清空全部灰度规则（注意：作用于该 dataId 下**所有服务**，不只单个服务）
- 查询当前生效规则：`GET /gateway/gray/rules`（只读；规则变更统一走 Nacos 发布，网关不提供写接口）

#### 9.3 决策优先级

对每个 `grayLb://` 请求，版本决策优先级从高到低：

| 优先级 | 决策来源 | 行为 | 指标 source |
|--------|---------|------|------------|
| 1 | 显式请求头 `version` | 按 header 值筛选实例；无匹配实例时总是回退全量（STRICT 不生效） | `header` |
| 2 | `forceRules` 白名单 | 请求头命中 `headerValues` 即固定版本；畸形条目（`headerName`/`headerValues`/`version` 为空）跳过 | `force` |
| 3 | `versions` 权重随机 | 按权重随机选定版本 | `weight` |
| 4 | 均未命中（无规则/未启用/versions 为空） | 不做版本筛选，全量实例参与（既有行为） | 无指标 |

**回退语义**（决策版本无匹配实例时）：

- `fallback=ALL`（默认）：回退全量实例，请求不失败
- `fallback=STRICT`：网关直接拒绝请求（404/503）；仅对 force/weight 决策生效，显式 header 决策恒为宽松回退

版本与 tag 筛选完成后，在候选实例内按 **Nacos 实例权重**随机选择（`metadata["nacos.weight"]`，默认 1.0），实例级权重与版本灰度相互独立。

**标签过滤（tag，开发者联调隔离，独立于规则引擎）**：

| 请求 header | 实例 metadata | 匹配结果 |
|------------|--------------|---------|
| 无 `tag` header | — | 仅无 tag 的实例参与（避免打到本地开发实例）；无 tag 实例为空时回退全量 |
| `tag: stanley` | 有 `tag=stanley` 的实例 | 仅匹配实例参与选择；无匹配时回退全量 |

#### 9.4 全链路灰度

路由 URI 使用 `grayLb://` 代替 `lb://` 即可启用灰度：

```json
[
  {
    "id": "infinite-system",
    "uri": "grayLb://infinite-system",
    "predicates": [
      { "name": "Path", "args": { "pattern": "/system/**" } }
    ],
    "filters": [
      { "name": "StripPrefix", "args": { "parts": "1" } }
    ]
  }
]
```

| URI Scheme | 负载均衡策略 |
|-----------|------------|
| `lb://服务名` | 默认 RoundRobin |
| `grayLb://服务名` | 灰度负载均衡（规则决策 + version + tag + 权重随机） |

Gateway 命中灰度决策后：

1. 将决策版本写入下游请求头 `x-gray-version`，供全链路灰度与日志排查使用
2. 同时回显到响应头 `x-gray-version`，联调/验收直接可见本次命中版本

下游接力配置：

| 链路 | 机制 | 配置 |
|------|------|------|
| 业务服务（HTTP 入口） | web starter 自动注册 `GrayContextWebFilter`，解析 `x-gray-version`/`tag` 请求头到 `GrayContextHolder` | 升级 starter 即生效，无需额外配置 |
| 服务间 Dubbo 调用 | `ContextPropagation` consumer/provider 过滤器自动附加/恢复 `x-gray-version` 与 `x-gray-tag` | 升级 starter 即生效 |
| Dubbo 灰度负载均衡 | `infiniteGray` LoadBalance 按 provider URL 参数 `gray-version` 匹配；无 attachment 或无匹配实例时回退全量 provider（宽松，不拒绝） | 消费端显式配置 `dubbo.consumer.loadbalance: infiniteGray`（不默认开启） |
| Dubbo 灰度实例标记 | 灰度 provider 以 `dubbo.provider.parameters.gray-version` 标记自身 | 值须与 Nacos 实例 `metadata.version` 保持一致 |

Dubbo 侧配置示例：

```yaml
# 消费端：启用灰度负载均衡（需显式配置，不自动激活）
dubbo:
  consumer:
    loadbalance: infiniteGray

# 灰度提供端：标记灰度版本（与 Nacos metadata.version 同值）
dubbo:
  provider:
    parameters:
      gray-version: v2
```

Nacos 实例侧（灰度实例注册元数据）：

```yaml
spring:
  cloud:
    nacos:
      discovery:
        metadata:
          version: v2   # 灰度版本标识，与 dubbo gray-version 保持同值
```

请求示例：

```bash
# 显式指定版本 — 路由到 v2 实例
curl -H "version: v2" http://localhost:9000/system/user/list

# 标签请求 — 路由到指定开发者的实例
curl -H "tag: stanley" http://localhost:9000/system/user/list

# 正常请求 — 由规则引擎按权重分流；无规则时走全量实例
curl http://localhost:9000/system/user/list

# 查看响应回显的命中版本
curl -si http://localhost:9000/system/user/list | grep -i x-gray-version

# 查询当前生效的灰度规则（只读）
curl http://localhost:9000/gateway/gray/rules
```

#### 9.5 指标与排查

**Prometheus 指标**：计数器 `gateway_gray_requests_total`，标签 `serviceId` / `version` / `source`（决策来源：`header` / `force` / `weight`）。

```promql
# 各版本流量速率
sum by (version) (rate(gateway_gray_requests_total[5m]))

# 某服务灰度版本流量占比
sum(rate(gateway_gray_requests_total{serviceId="infinite-system", version="v2"}[5m]))
  / sum(rate(gateway_gray_requests_total{serviceId="infinite-system"}[5m]))

# 各决策来源命中情况（显式/白名单/权重）
sum by (source) (rate(gateway_gray_requests_total[5m]))
```

注意：未命中决策（该服务无规则/未启用）或无匹配实例被拒绝（STRICT 拒绝路径，404/503）的请求**不产生指标**，排查 404 需结合响应与网关日志（`严格模式下没有版本` 的 WARN 日志）。

**排查三板斧**：

1. 响应头 `x-gray-version`：本次请求实际命中的版本（未命中决策时无该头）
2. `GET /gateway/gray/rules`：当前网关生效的灰度规则
3. Nacos 控制台：实例 `metadata.version` 是否与规则版本匹配

逐步放量、全量、回滚的完整操作流程见 [docs/gray-release-runbook.md](docs/gray-release-runbook.md)。

---

## 多环境配置

| 环境 | 配置文件 | Nacos 命名空间 | 日志级别 |
|------|---------|---------------|---------|
| dev | `application-dev.yml` | dev | DEBUG |
| test | `application-test.yml` | test | INFO |
| prod | `application-prod.yml` | prod | WARN |

**Nacos 配置加载顺序**：

```
infinite-common.yaml          ← 公共配置
infinite-microservice.yaml    ← 微服务通用配置
infinite-gateway.yaml         ← Gateway 通用配置
infinite-gateway-{env}.yaml   ← 环境特定配置
```

---

## Nacos 必要配置清单

部署前需在 Nacos 中创建以下配置：

| Data ID | Group | 命名空间 | 格式 | 必须 |
|---------|-------|---------|------|------|
| `gateway-routes` | `DEFAULT_GROUP` | 对应环境 | JSON | ✅ |
| `infinite-gateway-gw-flow-rules` | `SENTINEL_GROUP` | 对应环境 | JSON | 可选 |
| `infinite-gateway-gw-api-rules` | `SENTINEL_GROUP` | 对应环境 | JSON | 可选 |
| `infinite-gateway.yaml` | `DEFAULT_GROUP` | 对应环境 | YAML | 可选 |

---

## 技术栈

| 技术 | 版本 | 用途 |
|------|------|------|
| Spring Boot | 3.5.9 | 基础框架 |
| Spring Cloud Gateway | 4.3.0 | 响应式网关 |
| Spring Cloud Alibaba | 2023.0.3.3 | Nacos + Sentinel 集成 |
| Sentinel | 1.8.8 | 限流熔断 |
| Nacos | 2.4.2 | 注册中心 + 配置中心 |
| Knife4j | 4.5.0 | API 文档聚合 |
| Micrometer + Prometheus | — | 监控指标 |
| Logstash Logback Encoder | 8.0 | JSON 日志输出 |
