# infinite-spring-boot-starter-rpc

Dubbo RPC 集成 starter，提供服务调用、上下文传播、服务治理等能力。

---

## 1. 快速开始

### 1.1 引入依赖

```xml
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-rpc</artifactId>
</dependency>
```

### 1.2 启动类

使用 `@SpringDubboApplication` 一键开启 Dubbo + 服务发现：

```java
@SpringDubboApplication
public class ProviderApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProviderApplication.class, args);
    }
}
```

该注解等价于 `@SpringBootApplication` + `@EnableDubbo` + `@EnableDiscoveryClient`。

### 1.3 最小配置

```yaml
dubbo:
  application:
    name: ${spring.application.name}
  protocol:
    name: tri        # Triple 协议（Dubbo 3.x 推荐）
    port: 20880
  registry:
    address: nacos://127.0.0.1:8848
```

---

## 2. Dubbo 服务开发

### 2.1 定义接口（独立 API 模块）

```java
public interface UserService {
    UserDTO getById(Long id);
    List<UserDTO> listAll();
}
```

### 2.2 Provider：暴露服务

治理参数（timeout/retries）由框架级兜底统一提供（见 §5），注解只声明接口身份（version/group）：

```java
@DubboService(version = "1.0.0", group = "my_group")
public class UserServiceImpl implements UserService {
    @Override
    public UserDTO getById(Long id) { /* ... */ }

    @Override
    public List<UserDTO> listAll() { /* ... */ }
}
```

### 2.3 Consumer：引用服务

```java
@Service
public class UserConsumerService {

    @DubboReference(version = "1.0.0", check = false, timeout = 5000)
    private UserService userService;

    public UserDTO getUser(Long id) {
        return userService.getById(id);
    }
}
```

---

## 3. 上下文自动传播

Consumer → Provider 调用时，自动传播以下上下文信息：

| Attachment Key | 说明 | 来源 |
|---|---|---|
| `x-trace-id` | 链路追踪 ID | `TraceUtils.getTraceId()` |
| `x-user-id` | 用户 ID | `SecurityFrameworkUtil.getLoginUser()` |
| `x-tenant-id` | 租户 ID | `LoginUser.getTenantId()` |
| `x-dept-id` | 部门 ID | `SecurityFrameworkUtil.getLoginUserDeptId()` |
| `x-user-type` | 用户类型 | `LoginUser.getUserType()` |

### 3.1 零配置（推荐）

当 `infinite-spring-boot-starter-security` 与 `infinite-spring-boot-starter-rpc` 同时在 classpath 时，`SecurityRpcContextAutoConfiguration` 自动注册 `ContextHolder` Bean，无需任何配置。

上下文传播由 `infinite.rpc.context-propagation.enabled` 独立控制（默认开启），不依赖 Web 环境与 `infinite.rpc.lifecycle.*` 配置，纯 Dubbo Provider（非 Web 应用）同样生效。

### 3.2 自定义上下文提取

定义自己的 `ContextHolder` Bean 覆盖默认实现（`@ConditionalOnMissingBean` 自动让路）：

```java
@Bean
public ContextHolder contextHolder() {
    return () -> {
        LoginUser user = SecurityFrameworkUtil.getLoginUser();
        if (user == null) return null;
        return new ContextInfo(
            String.valueOf(user.getId()),
            user.getTenantId() != null ? String.valueOf(user.getTenantId()) : null,
            SecurityFrameworkUtil.getLoginUserDeptId() != null
                ? String.valueOf(SecurityFrameworkUtil.getLoginUserDeptId()) : null,
            user.getUserType() != null ? String.valueOf(user.getUserType()) : null
        );
    };
}
```

> `ContextHolder` 和 `ContextInfo` 定义在 `io.adana.infinite.framework.common.context` 包。

### 3.3 Provider 端读取

Provider 端通过 `RpcContext.getServerContext()` 获取传播的上下文：

```java
String userId = RpcContext.getServerContext()
    .getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_USER_ID);
```

---

## 4. 服务生命周期管理

基于 Actuator 端点提供 Dubbo 服务的上下线控制。

### 4.0 自动上线

默认 `auto-online=true`，应用启动后自动上线所有 Dubbo 服务。如需手动控制上线时机（如灰度发布场景），可关闭自动上线：

```yaml
infinite:
  rpc:
    lifecycle:
      auto-online: false  # 禁止自动上线，需通过 REST API 或编程式调用手动上线
```

### 4.1 REST API

| 方法 | 端点 | 说明 |
|---|---|---|
| GET | `/actuator/dubbo/services` | 查询所有服务 |
| GET | `/actuator/dubbo/services/{serviceKey}` | 查询服务状态 |
| POST | `/actuator/dubbo/services/{serviceKey}/online` | 上线服务 |
| POST | `/actuator/dubbo/services/{serviceKey}/offline` | 下线服务 |
| POST | `/actuator/dubbo/services/online/all` | 上线所有服务 |
| POST | `/actuator/dubbo/services/offline/all` | 下线所有服务 |

```bash
# 查询所有服务
curl http://localhost:8080/actuator/dubbo/services

# 下线指定服务（serviceKey 格式：interface:version:group）
curl -X POST http://localhost:8080/actuator/dubbo/services/com.example.UserService%3A1.0.0%3Adefault/offline
```

### 4.2 事件监听

```java
@Component
@Slf4j
public class ServiceLifecycleListener {

    @EventListener
    public void onServiceOnline(ServiceOnlineEvent event) {
        log.info("Service online: {}", event.getServiceInfo().getServiceKey());
    }

    @EventListener
    public void onServiceOffline(ServiceOfflineEvent event) {
        log.info("Service offline: {}", event.getServiceInfo().getServiceKey());
    }
}
```

### 4.3 编程式调用

```java
@Autowired
private DubboServiceLifecycleManager lifecycleManager;

// 查询所有服务
Map<String, ServiceBeanInfo> services = lifecycleManager.getAllServices();

// 检查服务状态
ServiceStatus status = lifecycleManager.getServiceStatus("com.example.UserService:1.0.0:default");

// 上线 / 下线
lifecycleManager.onlineService("com.example.UserService:1.0.0:default");
lifecycleManager.offlineService("com.example.UserService:1.0.0:default");
```

---

## 5. 治理参数框架级兜底

「注解管身份、配置管治理」：`@DubboService`/`@DubboReference` 注解只声明 version/group（接口身份），
timeout/retries 等治理参数由 `DubboGovernanceDefaultsAutoConfiguration` 提供全局兜底：

| 参数 | 兜底值 | 说明 |
|---|---|---|
| `retries` | `0` | **默认不重试**。非幂等写接口被 failover 重试会引发重复副作用（如 refresh token rotation 误判），幂等读接口可显式开启 |
| `timeout` | `5000` | 消费/提供两侧 5s，与历史注解默认一致 |

兜底 Bean 带 `@ConditionalOnMissingBean`：`dubbo.provider.*` / `dubbo.consumer.*` 配置或自定义 Bean 可覆盖；引用处注解显式声明的参数优先级最高。

---

## 6. 序列化方式

Dubbo 3.3.0 内置两种序列化，**无需额外依赖即可使用**：

| 序列化 | 协议默认 | 格式 | 特点 |
|---|---|---|---|
| **hessian2** | dubbo 协议 | 二进制 | 性能高，Java 生态成熟 |
| **fastjson2** | triple 协议 | JSON 二进制 | 安全性更好，跨语言兼容，Dubbo 3.x 推荐 |

### 6.1 当前默认

- 框架默认 `prefer=fastjson2`（Triple 协议推荐，协商机制：client 首选 fastjson2、server 兼容 hessian2，滚动升级安全）
- 通过 `DubboProtocolPreferSerializationBeanPostProcessor` 为既有 ProtocolConfig 设置默认值（不额外注册 ProtocolConfig，避免双协议导出）；用户显式配置 `dubbo.protocol.prefer-serialization` 时优先

### 6.2 切换首选序列化

通过 infinite 配置（框架通过 BPP 自动应用到既有 ProtocolConfig，无需手动配置 Dubbo 原生项）：

```yaml
infinite:
  rpc:
    serialization:
      prefer: fastjson2  # 默认值；设为 hessian2 回退 Dubbo 原生默认
```

或直接使用 Dubbo 原生配置项（显式配置优先于框架默认值）：

```yaml
dubbo:
  protocol:
    prefer-serialization: fastjson2  # 首选序列化（可选 hessian2 / fastjson2）
```

### 6.3 序列化安全加固

Hessian2 存在历史反序列化漏洞风险。生产环境建议开启安全检查：

```yaml
infinite:
  rpc:
    serialization:
      security-check-enabled: true    # 开启序列化安全检查
      allow-list:                     # 白名单包前缀（默认 io.adana）
        - io.adana
        - com.example                 # 追加自定义业务包
      block-list:                     # 黑名单类名（优先级高于白名单）
        - org.apache.commons.collections.functors
```

开启后，Dubbo 仅允许反序列化白名单包前缀下的类，黑名单中的类无论是否在白名单中都不允许。

---

## 7. 内置 Filter

以下 Filter 通过 Dubbo SPI `@Activate` 自动激活，无需手动注册。

| Filter | 侧 | order | 说明 |
|---|---|---|---|
| `contextPropagationConsumerFilter` | Consumer | -9000 | 上下文传播：注入 traceId、userId 等 Attachment |
| `exceptionDecodeConsumerFilter` | Consumer | -8900 | 异常解码：异常反序列化退化时，从 Attachment 还原业务异常（见 §7.1） |
| `contextPropagationProviderFilter` | Provider | -9000 | 上下文接收：从 Attachment 还原到 RpcContext |
| `rpcAccessLogFilter` | Both | -8000 | 访问日志：记录接口、方法、耗时，慢调用（>3s）WARN 级别 |
| `providerExceptionFilter` | Provider | -7000 | 异常处理：记录堆栈并将业务异常 code/msg 写入响应 Attachment（见 §7.1） |
| `inFlightRequestFilter` | Provider | -6000 | 在途请求计数：配合优雅停机等待请求完成 |

### 7.1 异常传播契约

Provider 抛出的异常通过两条通道传递给 Consumer，业务错误码跨进程稳定：

1. **主通道（类型化异常）**：`ServerException` 等业务异常实例随响应**原样传递**（不包装）。消费方 classpath 存在异常类型时（`infinite-common` 必在依赖中），`code`/`msg` 完整保留，可直接 catch 处理。
2. **降级通道（Attachment）**：`providerExceptionFilter` 将 `x-exception-code` / `x-exception-msg` 写入响应 Attachment。当异常反序列化退化（消费方收到 `RpcException`，如异常类型不在消费方 classpath、序列化失败）时，`exceptionDecodeConsumerFilter` 依据 Attachment 还原为 `ServerException(code, msg)`：

```java
// Consumer 端：统一按业务异常处理，无需解析 RpcException
try {
    userService.getById(id);
} catch (ServerException e) {
    log.warn("业务失败: code={}, msg={}", e.getCode(), e.getMsg());
}
```

> RpcException（超时、序列化失败等框架异常）不携带 code 标记，原样透传，保留框架语义；无业务错误码的未知异常仅写 `x-exception-msg`。

---

## 7.5 Sentinel 规则数据源约定装配

引入 `spring-cloud-starter-alibaba-sentinel` 后，starter 自动按约定注册 flow + degrade 两类 Nacos 规则数据源，
业务服务**仅需在 Nacos 配置规则 JSON**，无需在本地 yml 重复数据源样板：

| 约定项 | 值 |
|---|---|
| dataId | `${spring.application.name}-flow-rules` / `${spring.application.name}-degrade-rules` |
| groupId | `SENTINEL_GROUP`（与定制版 Dashboard 推送约定一致） |
| server-addr / namespace | 复用 `spring.cloud.nacos.server-addr` / `spring.cloud.nacos.discovery.namespace` |

让位规则（显式配置永远优先）：

- `infinite.rpc.sentinel.enabled=false`（Provider 侧如 infrabase）→ 整体跳过
- 用户已为某 rule-type 显式配置数据源 → 该类型不自动装配
- 约定属性以最低优先级注入（`addLast`），任何精确 key 的显式配置均可覆盖

实现：`SentinelNacosRuleDefaultsEnvironmentPostProcessor`（EnvironmentPostProcessor，晚于 ConfigData 加载，
能读到本地 yml 与 per-app Nacos 配置）。

---

## 8. 配置参考

```yaml
infinite:
  rpc:
    context-propagation:
      enabled: true          # Consumer -> Provider 上下文传播（默认 true，独立于 Web 环境与 lifecycle 开关）
    lifecycle:
      enabled: true          # 服务生命周期管理（默认 true）
      auto-online: true      # 启动时自动上线所有服务（默认 true，设为 false 需手动上线）
    metrics:
      enabled: true          # Dubbo Metrics 收集开关（默认 true，false 禁用内部指标收集；指标经 dubbo-metrics-default + micrometer 暴露）
    sentinel:
      enabled: true          # Sentinel 限流降级（默认 true）
      datasource-enabled: true  # Nacos 规则数据源约定装配（默认 true，见 §7.5）
    access-log:
      enabled: true          # RPC 访问日志（默认 true）
    graceful-shutdown:
      enabled: true          # 优雅停机（默认 true）
      timeout-ms: 30000      # 等待在途请求超时（默认 30s）
    serialization:
      prefer: fastjson2       # 首选序列化（默认 fastjson2，协商机制；设为 hessian2 回退 Dubbo 原生默认）
      security-check-enabled: false  # 序列化安全检查（默认关闭，生产建议开启）
      allow-list:             # 白名单包前缀
        - io.adana
      block-list: []          # 黑名单类名
```
