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
| **灰度路由** | 基于 header[version] + tag 的灰度负载均衡，Nacos 权重随机选择 |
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

### 9. 灰度路由

基于请求 header 中的 `version` 和 `tag` 实现 Gateway 层灰度路由，支持按版本和标签筛选服务实例，并结合 Nacos 权重进行随机选择。

#### 核心组件

| 组件 | 职责 |
|------|------|
| `GrayReactiveLoadBalancerClientFilter` | 全局过滤器，拦截 `grayLb://` 路由请求 |
| `GrayLoadBalancer` | 负载均衡核心，按 version + tag 筛选实例，权重随机选择 |

#### 工作流程

```
请求 → Gateway 路由匹配 → grayLb://infinite-system
         │
         ▼
  GrayReactiveLoadBalancerClientFilter（order 更高，优先拦截）
         │
         ▼
  GrayLoadBalancer.choose(request)
         │
         ├─ 1. 提取 header[version]  → 按 metadata[version] 筛选实例
         ├─ 2. 提取 header[tag]      → 按 metadata[tag] 筛选实例
         │     （无匹配时回退到全量实例）
         │
         └─ 3. Nacos 权重随机选择 → 返回 ServiceInstance
```

#### 路由配置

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
| `grayLb://服务名` | 灰度负载均衡（version + tag + 权重） |

#### 灰度规则

**版本匹配（version）**：

| 请求 header | 实例 metadata | 匹配结果 |
|------------|--------------|---------|
| 无 `version` header | — | 所有实例参与选择 |
| `version: v2` | 有 `version=v2` 的实例 | 仅匹配实例参与选择 |
| `version: v2` | 无 `version=v2` 的实例 | 回退到全量实例 |

**标签匹配（tag）**：

| 请求 header | 实例 metadata | 匹配结果 |
|------------|--------------|---------|
| 无 `tag` header | — | 仅无 tag 的实例参与（避免打到本地开发实例） |
| `tag: stanley` | 有 `tag=stanley` 的实例 | 仅匹配实例参与选择 |
| `tag: stanley` | 无 `tag=stanley` 的实例 | 回退到全量实例 |

#### Nacos 实例配置

在 Nacos 控制台为灰度实例设置 metadata 和权重：

```yaml
# 灰度实例（v2 版本）
spring:
  cloud:
    nacos:
      discovery:
        metadata:
          version: v2        # 灰度版本标识
        weight: 0.1          # 灰度流量比例（10%）

# 正式实例（默认版本）
spring:
  cloud:
    nacos:
      discovery:
        metadata:
          version: v1        # 或不设置，作为默认版本
        weight: 0.9          # 正式流量比例（90%）
```

#### 请求示例

```bash
# 灰度请求 — 路由到 v2 实例
curl -H "version: v2" http://localhost:9000/system/user/list

# 标签请求 — 路由到指定开发者的实例
curl -H "tag: stanley" http://localhost:9000/system/user/list

# 组合使用 — 路由到指定开发者的 v2 实例
curl -H "version: v2" -H "tag: stanley" http://localhost:9000/system/user/list

# 正常请求 — 不带 header，走全量实例
curl http://localhost:9000/system/user/list
```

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
