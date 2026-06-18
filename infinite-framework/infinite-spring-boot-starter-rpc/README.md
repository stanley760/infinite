# infinite-spring-boot-starter-rpc

Dubbo + Feign RPC 集成 starter，提供服务调用、上下文传播、服务治理等能力。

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
    name: dubbo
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

```java
@DubboService(version = "1.0.0", timeout = 5000)
public class UserServiceImpl implements UserService {
    @Override
    public UserDTO getById(Long id) { /* ... */ }

    @Override
    public List<UserDTO> listAll() { /* ... */ }
}
```

### 2.3 Consumer：引用服务

**方式一：@DubboReference（原生）**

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

**方式二：@FeignClient（声明式，底层 Dubbo 协议）**

```java
@FeignClient(name = "userService")
public interface UserServiceClient {

    @GetMapping("/user/{id}")
    UserDTO getById(@PathVariable("id") Long id);

    @GetMapping("/users")
    List<UserDTO> listAll();
}
```

启动类需添加 `@EnableFeignClients`：

```java
@SpringDubboApplication
@EnableFeignClients(basePackages = "com.example.client")
public class ConsumerApplication { /* ... */ }
```

> Feign 调用 Dubbo 由 `DubboFeignBuilder` 自动桥接，无需额外配置。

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

## 6. 序列化方式

Dubbo 3.3.0 内置两种序列化，**无需额外依赖即可使用**：

| 序列化 | 协议默认 | 格式 | 特点 |
|---|---|---|---|
| **hessian2** | dubbo 协议 | 二进制 | 性能高，Java 生态成熟 |
| **fastjson2** | triple 协议 | JSON 二进制 | 安全性更好，跨语言兼容，Dubbo 3.x 推荐 |

### 6.1 当前默认

- 使用 `dubbo` 协议 → 默认 **Hessian2** 序列化
- 使用 `tri`（Triple）协议 → 默认 **FastJson2** 序列化

### 6.2 切换首选序列化

通过 Dubbo 原生配置项切换（如将 dubbo 协议切换为 fastjson2）：

```yaml
dubbo:
  protocol:
    name: dubbo
    prefer-serialization: fastjson2  # 首选序列化（可选 hessian2 / fastjson2）
```

或通过 infinite 配置（自动设置，无需手动配置 Dubbo 原生项）：

```yaml
infinite:
  rpc:
    serialization:
      prefer: fastjson2  # 自动注册 ProtocolConfig，设置 preferSerialization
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
| `contextPropagationProviderFilter` | Provider | -9000 | 上下文接收：从 Attachment 还原到 RpcContext |
| `rpcAccessLogFilter` | Both | -8000 | 访问日志：记录接口、方法、耗时，慢调用（>3s）WARN 级别 |
| `providerExceptionFilter` | Provider | -7000 | 异常处理：捕获非 RpcException，包装为 `RpcException(BIZ_EXCEPTION)` |
| `inFlightRequestFilter` | Provider | -6000 | 在途请求计数：配合优雅停机等待请求完成 |

---

## 8. 配置参考

```yaml
infinite:
  rpc:
    lifecycle:
      enabled: true          # 服务生命周期管理（默认 true）
      auto-online: true      # 启动时自动上线所有服务（默认 true，设为 false 需手动上线）
    metrics:
      enabled: true          # Dubbo Metrics 收集开关（默认 true，false 禁用内部指标收集）
      prometheus-enabled: true  # Prometheus 端点暴露（默认 true，false 不暴露 Dubbo 指标到 Prometheus）
    sentinel:
      enabled: true          # Sentinel 限流降级（默认 true）
    access-log:
      enabled: true          # RPC 访问日志（默认 true）
    graceful-shutdown:
      enabled: true          # 优雅停机（默认 true）
      timeout-ms: 30000      # 等待在途请求超时（默认 30s）
    serialization:
      prefer: hessian2       # 首选序列化（默认 hessian2；设为 fastjson2 自动注册 ProtocolConfig）
      security-check-enabled: false  # 序列化安全检查（默认关闭，生产建议开启）
      allow-list:             # 白名单包前缀
        - io.adana
      block-list: []          # 黑名单类名
```
