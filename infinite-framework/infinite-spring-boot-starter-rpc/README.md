# infinite-spring-boot-starter-rpc

## 功能概述

`infinite-spring-boot-starter-rpc` 模块提供了 **Feign** 和 **Dubbo** 两种 RPC 调用方式的统一集成支持：

- **Feign 风格调用 Dubbo**：使用 Feign 的声明式语法调用 Dubbo 服务
- **Dubbo 服务管理**：提供服务上线、下线、状态查询等运维能力

---

## 一、Feign + Dubbo 整合使用

### 1.1 核心特性

通过 `DubboFeignBuilder`，你可以使用 Feign 的 `@FeignClient` 注解风格来调用 Dubbo 服务，同时保持 Dubbo 的高性能 RPC 通信能力。

```java
// Feign 风格的接口定义
@FeignClient(name = "userService")  // 实际使用 Dubbo 协议调用
public interface UserServiceApi {
    @GetMapping("/user/{id}")
    UserDTO getUserById(@PathVariable("id") Long id);

    @PostMapping("/user")
    UserDTO createUser(@RequestBody UserDTO user);
}
```

### 1.2 服务提供者（Provider）

#### 1.2.1 定义服务接口

```java
package com.example.api;

import java.util.List;

/**
 * 用户服务接口
 * 需要被 Provider 实现和 Consumer 调用
 */
public interface UserService {

    /**
     * 根据ID查询用户
     */
    UserDTO getById(Long id);

    /**
     * 查询所有用户
     */
    List<UserDTO> listAll();

    /**
     * 创建用户
     */
    UserDTO create(UserDTO user);

    /**
     * 更新用户
     */
    UserDTO update(UserDTO user);

    /**
     * 删除用户
     */
    boolean delete(Long id);
}
```

#### 1.2.2 实现服务（使用 @DubboService）

```java
package com.example.provider.service.impl;

import com.example.api.UserService;
import com.example.api.dto.UserDTO;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * 用户服务实现
 *
 * @DubboService 注解将服务暴露为 Dubbo 服务
 */
@DubboService(
    version = "1.0.0",
    group = "default",
    timeout = 5000,
    retries = 2
)
public class UserServiceImpl implements UserService {

    @Override
    public UserDTO getById(Long id) {
        // 实际业务逻辑
        UserDTO user = new UserDTO();
        user.setId(id);
        user.setName("User-" + id);
        user.setEmail("user" + id + "@example.com");
        return user;
    }

    @Override
    public List<UserDTO> listAll() {
        // 实际业务逻辑
        return List.of(
            new UserDTO(1L, "Alice", "alice@example.com"),
            new UserDTO(2L, "Bob", "bob@example.com")
        );
    }

    @Override
    public UserDTO create(UserDTO user) {
        // 实际业务逻辑：保存到数据库
        user.setId(System.currentTimeMillis());
        return user;
    }

    @Override
    public UserDTO update(UserDTO user) {
        // 实际业务逻辑：更新数据库
        return user;
    }

    @Override
    public boolean delete(Long id) {
        // 实际业务逻辑：从数据库删除
        return true;
    }
}
```

#### 1.2.3 Provider 配置

```yaml
# application.yml
spring:
  application:
    name: user-service-provider

dubbo:
  application:
    name: ${spring.application.name}
  protocol:
    name: dubbo
    port: 20880
  registry:
    address: nacos://127.0.0.1:8848  # 或 zookeeper://127.0.0.1:2181
  scan:
    base-packages: com.example.provider.service  # 扫描 @DubboService 注解的包

# Dubbo 服务生命周期管理配置
infinite:
  rpc:
    lifecycle:
      enabled: true
      auto-online: true
```

### 1.3 服务消费者（Consumer）

#### 1.3.1 使用 Feign 风格调用

```java
package com.example.consumer.client;

import com.example.api.dto.UserDTO;
import org.springframework.cloud.openfeign.FeignClient;

import java.util.List;

/**
 * 用户服务 Feign 客户端
 *
 * 使用 @FeignClient 注解，底层通过 Dubbo 协议调用
 */
@FeignClient(
    name = "userService",           // 服务名称（仅用于标识）
    url = "dubbo://localhost:20880" // Dubbo 服务地址（可选，注册中心自动发现）
)
public interface UserServiceClient {

    @GetMapping("/user/{id}")
    UserDTO getById(@PathVariable("id") Long id);

    @GetMapping("/users")
    List<UserDTO> listAll();

    @PostMapping("/user")
    UserDTO create(@RequestBody UserDTO user);

    @PutMapping("/user")
    UserDTO update(@RequestBody UserDTO user);

    @DeleteMapping("/user/{id}")
    Boolean delete(@PathVariable("id") Long id);
}
```

#### 1.3.2 使用 Feign 客户端

```java
package com.example.consumer.controller;

import com.example.api.dto.UserDTO;
import com.example.consumer.client.UserServiceClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户控制器
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserServiceClient userServiceClient;

    @GetMapping("/{id}")
    public UserDTO getUser(@PathVariable Long id) {
        return userServiceClient.getById(id);
    }

    @GetMapping("/list")
    public List<UserDTO> listUsers() {
        return userServiceClient.listAll();
    }

    @PostMapping
    public UserDTO createUser(@RequestBody UserDTO user) {
        return userServiceClient.create(user);
    }

    @PutMapping
    public UserDTO updateUser(@RequestBody UserDTO user) {
        return userServiceClient.update(user);
    }

    @DeleteMapping("/{id}")
    public Boolean deleteUser(@PathVariable Long id) {
        return userServiceClient.delete(id);
    }
}
```

#### 1.3.3 Consumer 配置

```yaml
# application.yml
spring:
  application:
    name: user-service-consumer

# 启用 Feign 客户端
feign:
  client:
    config:
      default:
        connectTimeout: 5000
        readTimeout: 5000

dubbo:
  application:
    name: ${spring.application.name}
  registry:
    address: nacos://127.0.0.1:8848  # 与 Provider 相同的注册中心
  consumer:
    timeout: 5000
    retries: 2
    check: false  # 启动时不检查服务可用性
```

#### 1.3.4 启动类配置

```java
package com.example.consumer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 消费者启动类
 */
@SpringBootApplication
@EnableFeignClients(basePackages = "com.example.consumer.client")
public class ConsumerApplication {
    public static void main(String[] args) {
        SpringApplication.run(ConsumerApplication.class, args);
    }
}
```

---

## 二、纯 Dubbo 方式使用

如果不使用 Feign 风格，也可以直接使用 Dubbo 的原生方式。

### 2.1 服务提供者

```java
package com.example.provider.service.impl;

import com.example.api.UserService;
import com.example.api.dto.UserDTO;
import org.apache.dubbo.config.annotation.DubboService;

@DubboService(
    version = "1.0.0",
    group = "default"
)
public class UserServiceImpl implements UserService {
    // 实现代码同上
}
```

### 2.2 服务消费者

```java
package com.example.consumer.service;

import com.example.api.UserService;
import com.example.api.dto.UserDTO;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 使用 Dubbo 原生方式引用服务
 */
@Service
public class UserConsumerService {

    @DubboReference(
        version = "1.0.0",
        group = "default",
        check = false,
        timeout = 5000
    )
    private UserService userService;

    public UserDTO getUser(Long id) {
        return userService.getById(id);
    }

    public List<UserDTO> listUsers() {
        return userService.listAll();
    }

    public UserDTO createUser(UserDTO user) {
        return userService.create(user);
    }
}
```

---

## 三、配置说明

### 3.1 Maven 依赖

```xml
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-rpc</artifactId>
    <version>${infinite.version}</version>
</dependency>
```

### 3.2 配置参数

| 参数 | 说明 | 默认值 |
|------|------|--------|
| `dubbo.application.name` | 应用名称 | `${spring.application.name}` |
| `dubbo.protocol.name` | 协议名称 | `dubbo` |
| `dubbo.protocol.port` | 协议端口 | `20880` |
| `dubbo.registry.address` | 注册中心地址 | - |
| `dubbo.scan.base-packages` | 服务扫描包路径 | - |
| `dubbo.consumer.timeout` | 消费者超时时间 | `1000` |
| `dubbo.consumer.retries` | 消费者重试次数 | `2` |
| `dubbo.consumer.check` | 启动时检查服务 | `true` |

### 3.3 服务生命周期管理配置

```yaml
infinite:
  rpc:
    lifecycle:
      enabled: true        # 启用服务生命周期管理
      auto-online: true    # 启动时自动上线所有服务
    metrics:
      enabled: true            # 启用 Micrometer 指标收集
      prometheus-enabled: true  # 启用 Prometheus 端点

management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus,dubbo  # 暴露端点
```

---

## 四、Dubbo 服务生命周期管理

### 4.1 架构设计

```
┌─────────────────────────────────────────────────────────────────────┐
│                    Service Lifecycle Management                     │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│  ┌───────────────────────────────────────────────────────────────┐ │
│  │            DubboServiceLifecycleEndpoint                       │ │
│  │            (Actuator REST API)                                │ │
│  │  GET  /actuator/dubbo/services        - 查询服务列表           │ │
│  │  GET  /actuator/dubbo/services/{id}   - 查询服务状态           │ │
│  │  POST /actuator/dubbo/services/{id}/online   - 上线服务        │ │
│  │  POST /actuator/dubbo/services/{id}/offline  - 下线服务        │ │
│  └───────────────────────────────────────────────────────────────┘ │
│                              │                                      │
│                              ▼                                      │
│  ┌───────────────────────────────────────────────────────────────┐ │
│  │              DubboServiceLifecycleManager                      │ │
│  │              (核心管理逻辑)                                     │ │
│  └───────────────────────────────────────────────────────────────┘ │
│                                                                     │
└─────────────────────────────────────────────────────────────────────┘
```

### 4.2 REST API

| 方法 | 端点 | 说明 |
|------|------|------|
| GET | `/actuator/dubbo/services` | 查询所有服务 |
| GET | `/actuator/dubbo/services/{serviceKey}` | 查询服务状态 |
| POST | `/actuator/dubbo/services/{serviceKey}/online` | 上线服务 |
| POST | `/actuator/dubbo/services/{serviceKey}/offline` | 下线服务 |

### 4.3 使用示例

```bash
# 查询所有服务
curl http://localhost:8080/actuator/dubbo/services

# 查询指定服务状态（需要对 serviceKey 进行 URL 编码）
curl http://localhost:8080/actuator/dubbo/services/com.example.UserService%3A1.0.0%3Adefault

# 上线服务
curl -X POST http://localhost:8080/actuator/dubbo/services/com.example.UserService%3A1.0.0%3Adefault/online

# 下线服务
curl -X POST http://localhost:8080/actuator/dubbo/services/com.example.UserService%3A1.0.0%3Adefault/offline
```

### 4.4 事件监听

```java
@Component
@Slf4j
public class ServiceLifecycleListener {

    @EventListener
    public void onServiceOnline(ServiceOnlineEvent event) {
        ServiceBeanInfo serviceInfo = event.getServiceInfo();
        log.info("Service online: {}", serviceInfo.getServiceKey());
    }

    @EventListener
    public void onServiceOffline(ServiceOfflineEvent event) {
        ServiceBeanInfo serviceInfo = event.getServiceInfo();
        log.info("Service offline: {}", serviceInfo.getServiceKey());
    }
}
```

### 4.5 编程式使用

```java
@Service
public class ServiceManagementService {

    @Autowired
    private DubboServiceLifecycleManager lifecycleManager;

    public void manageService() {
        // 获取所有服务
        Map<String, ServiceBeanInfo> services = lifecycleManager.getAllServices();

        // 检查服务状态
        ServiceStatus status = lifecycleManager.getServiceStatus("com.example.UserService:1.0.0:default");

        // 上线服务
        lifecycleManager.onlineService("com.example.UserService:1.0.0:default");

        // 下线服务
        lifecycleManager.offlineService("com.example.UserService:1.0.0:default");
    }
}
```

---

## 五、完整示例项目结构

```
project/
├── user-api/                          # API 模块（接口定义）
│   └── src/main/java/
│       └── com/example/api/
│           ├── UserService.java       # 服务接口
│           └── dto/
│               └── UserDTO.java       # 数据传输对象
│
├── user-provider/                     # 服务提供者
│   └── src/main/java/
│       └── com/example/provider/
│           ├── ProviderApplication.java
│           └── service/impl/
│               └── UserServiceImpl.java
│   └── src/main/resources/
│       └── application.yml
│
└── user-consumer/                     # 服务消费者
    └── src/main/java/
        └── com/example/consumer/
            ├── ConsumerApplication.java
            ├── client/
            │   └── UserServiceClient.java  # Feign 客户端
            └── controller/
                └── UserController.java
    └── src/main/resources/
        └── application.yml
```
1. 上下文传播解耦设计
```java
// ContextHolder 和 ContextInfo 定义在 infinite-common 模块中（io.adana.infinite.framework.common.context），
// RPC 模块只消费接口，不依赖 Security。

// ✅ 零配置自动传播（推荐）
// 当 infinite-spring-boot-starter-security 与 infinite-spring-boot-starter-rpc 同时在 classpath 时，
// SecurityRpcContextAutoConfiguration 会自动注册基于 SecurityFrameworkUtil 的 ContextHolder Bean，
// 业务模块无需任何配置即可获得完整的用户上下文传播能力。

// ✅ 自定义上下文提取（覆盖默认实现）
// 如需自定义上下文提取逻辑，只需定义自己的 ContextHolder Bean，
// @ConditionalOnMissingBean 会自动让路：
@Bean
public ContextHolder contextHolder() {
    return () -> {
        LoginUser user = SecurityFrameworkUtil.getLoginUser();
        if (user == null) return null;
        return new ContextInfo(
            String.valueOf(user.getId()),
            user.getTenantId() != null ? String.valueOf(user.getTenantId()) : null,
            SecurityFrameworkUtil.getLoginUserDeptId() != null ? String.valueOf(SecurityFrameworkUtil.getLoginUserDeptId()) : null,
            user.getUserType() != null ? String.valueOf(user.getUserType()) : null
        );
    };
}
```


2. Dubbo SPI 自动激活

Filter 通过 @Activate 注解自动激活，无需手动配置：

Consumer 侧：contextPropagationConsumerFilter（order=-9000）+ rpcAccessLogFilter
Provider 侧：contextPropagationProviderFilter + inFlightRequestFilter + providerExceptionFilter + rpcAccessLogFilter
3. YAML 开关控制
```yaml
infinite:
  rpc:
    sentinel:
      enabled: true        # Sentinel 限流降级
    access-log:
      enabled: true        # RPC 访问日志
    graceful-shutdown:
      enabled: true         # 优雅停机
      timeout-ms: 30000    # 等待在途请求超时

```
---

## 六、注意事项

1. **注册中心**: 确保 Nacos/ZooKeeper 等注册中心已启动
2. **Actuator 端点**: 服务生命周期管理需要启用 Actuator
3. **服务唯一标识**: `serviceKey` 格式为 `interface:version:group`
4. **Feign 注解**: 使用 `@FeignClient` 时，URL 中的 Dubbo 地址可选，注册中心会自动发现服务
5. **接口一致性**: Provider 实现和 Consumer 调用必须使用相同的接口定义
