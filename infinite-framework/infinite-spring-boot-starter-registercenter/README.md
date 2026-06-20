# infinite-spring-boot-starter-registercenter

基于 Spring Cloud Alibaba Nacos 的注册中心与配置中心自定义 Starter，支持多环境共享/扩展配置的自动加载。

> **适配 Spring Boot 3.x + Spring Cloud Alibaba 2023.0.x**

---

## 目录

- [功能概述](#功能概述)
- [版本兼容性](#版本兼容性)
- [快速开始](#快速开始)
- [核心机制](#核心机制)
- [配置属性](#配置属性)
- [多环境配置](#多环境配置)
- [共享配置与扩展配置](#共享配置与扩展配置)
- [Nacos Data ID 规范](#nacos-data-id-规范)
- [架构设计](#架构设计)
- [源码结构](#源码结构)
- [核心类说明](#核心类说明)
- [常见问题](#常见问题)

---

## 功能概述

本 Starter 在 Spring Cloud Alibaba Nacos 基础之上，提供了以下增强能力：

1. **多环境自动隔离** — 根据 `spring.profiles.active` 自动加载对应环境的共享配置和扩展配置
2. **共享配置加载** — 自动加载 Nacos 上的公共配置文件（如 `infinite-common.yml`），所有微服务共享
3. **扩展配置加载** — 自动加载 Nacos 上的微服务专属配置文件（如 `infinite-microservice.yml`）
4. **Namespace 透传** — 配置文件自动继承当前环境的 namespace，无需手动指定
5. **配置动态刷新** — 支持指定配置文件的动态刷新（Nacos 推送 → 应用实时更新）
6. **多格式支持** — 支持 `properties`、`yaml`、`yml`、`json`、`xml` 五种配置格式

---

## 版本兼容性

| 依赖                   | 版本                   |
|----------------------|----------------------|
| Spring Boot          | 3.x（3.5.x+）          |
| Spring Cloud         | 2025.0.x / 2024.0.x  |
| Spring Cloud Alibaba | 2023.0.3.3+          |
| Nacos Client         | 2.4.2+               |
| Jakarta EE           | jakarta.*（非 javax.*） |

> ⚠️ **不支持 Spring Boot 2.x**。如需在 Spring Boot 2.x 使用，请使用旧版（基于 Bootstrap 上下文的版本）。

---

## 快速开始

### 1. 引入依赖

在微服务模块的 `pom.xml` 中添加：

```xml

<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-registercenter</artifactId>
</dependency>
```

> 该 Starter 已包含 `spring-cloud-starter-alibaba-nacos-config` 和 `spring-cloud-starter-alibaba-nacos-discovery`
> ，无需重复引入。

### 2. 配置 application.yml

```yaml
spring:
  application:
    name: your-service-name
  profiles:
    active: dev
  config:
    import: optional:nacos:your-service-name.yaml?refresh-enabled=true&group=DEFAULT_GROUP&namespace=${spring.profiles.active:dev}
  cloud:
    nacos:
      server-addr: 192.168.117.2:8848
      username: nacos
      password: nacos
      discovery:
        namespace: ${spring.profiles.active:dev}
        group: DEFAULT_GROUP
```

### 3. 在 Nacos 创建配置文件

在 Nacos 控制台的对应命名空间（如 `dev`）下创建以下配置：

| Data ID                     | Group         | 格式   | 说明           |
|-----------------------------|---------------|------|--------------|
| `infinite-common.yml`       | DEFAULT_GROUP | YAML | 所有微服务共享的公共配置 |
| `infinite-microservice.yml` | DEFAULT_GROUP | YAML | 微服务通用扩展配置    |
| `your-service-name.yaml`    | DEFAULT_GROUP | YAML | 当前应用的主配置     |

### 4. 启动应用

```bash
# 默认 dev 环境
java -jar your-service.jar

# 指定环境
java -jar your-service.jar --spring.profiles.active=test
```

---

## 核心机制

### 配置加载流程

```
┌─────────────────────────────────────────────────────────┐
│                  Spring Boot 启动流程                      │
├─────────────────────────────────────────────────────────┤
│                                                         │
│  1. 加载 application.yml（本地主配置）                     │
│     ↓                                                   │
│  2. 加载 application-{profile}.yml（本地环境配置）         │
│     ↓                                                   │
│  3. spring.config.import → 加载 Nacos 主配置              │
│     （your-service-name.yaml）                           │
│     ↓                                                   │
│  4. NacosExtraConfigEnvironmentPostProcessor              │
│     → 加载共享配置 infinite-common.yml                    │
│     → 加载扩展配置 infinite-microservice.yml              │
│     ↓                                                   │
│  5. NacosConfigAutoConfiguration                        │
│     → 注册 CustomerNacosConfigProperties Bean            │
│     → 注册 NacosExtraConfigLoader Bean                   │
│                                                         │
└─────────────────────────────────────────────────────────┘
```

### 配置优先级（从低到高）

```
application.yml                 ← 最低优先级（本地默认）
  ↓
application-{profile}.yml       ← 本地环境覆盖
  ↓
infinite-common.yml (Nacos)    ← 远程共享配置
  ↓
infinite-microservice.yml      ← 远程扩展配置
  ↓
your-service-name.yaml (Nacos) ← 远程应用主配置（最高优先级）
```

> 同名属性，高优先级覆盖低优先级。

---

## 配置属性

### 本地可配置属性

以下属性在 `application.yml` 或 `application-{profile}.yml` 中配置：

```yaml
spring:
  profiles:
    active: dev                          # 当前环境（自动映射到 EnvironmentEnum）
  config:
    import: # 通过 spring.config.import 加载 Nacos 配置
      - optional:nacos:your-service.yaml?refresh-enabled=true&group=DEFAULT_GROUP&namespace=${spring.profiles.active:dev}
  cloud:
    nacos:
      server-addr: 192.168.117.2:8848    # Nacos 服务器地址
      username: nacos
      password: nacos
      config:
        enabled: true                    # 是否启用 Nacos 配置（默认 true）
        namespace: dev                   # 命名空间（环境隔离）
        group: DEFAULT_GROUP             # 配置分组
```

> ⚠️ `spring.cloud.nacos.config.shared-configs` 和 `extension-configs` 在 Spring Boot 3.x 中**不会被自动加载**，请使用
`spring.config.import` 或 `EnvironmentEnum` 代替。

### CustomerNacosConfigProperties 完整属性

| 属性              | 类型                | 默认值             | 说明                                                  |
|-----------------|-------------------|-----------------|-----------------------------------------------------|
| `env`           | `EnvironmentEnum` | —               | 当前环境（dev/test/prod），由 `spring.profiles.active` 自动映射 |
| `nacosEnabled`  | `Boolean`         | `true`          | 是否启用 Nacos 配置加载                                     |
| `serverAddr`    | `String`          | —               | Nacos 服务器地址                                         |
| `encode`        | `String`          | —               | 编码格式                                                |
| `group`         | `String`          | `DEFAULT_GROUP` | 配置分组                                                |
| `prefix`        | `String`          | —               | 配置前缀                                                |
| `fileExtension` | `String`          | `properties`    | 配置文件扩展名                                             |
| `timeout`       | `int`             | `3000`          | 获取配置超时时间（ms）                                        |
| `endpoint`      | `String`          | —               | Nacos endpoint                                      |
| `namespace`     | `String`          | —               | 命名空间 ID                                             |
| `accessKey`     | `String`          | —               | Nacos accessKey                                     |
| `secretKey`     | `String`          | —               | Nacos secretKey                                     |
| `contextPath`   | `String`          | —               | Nacos context path                                  |
| `clusterName`   | `String`          | —               | 集群名称                                                |
| `name`          | `String`          | —               | 服务名称                                                |
| `extConfigs`    | `List<Config>`    | —               | 扩展配置列表                                              |
| `sharedConfigs` | `List<Config>`    | —               | 共享配置列表                                              |

### Config 子属性

| 属性          | 类型        | 默认值             | 说明                     |
|-------------|-----------|-----------------|------------------------|
| `id`        | `String`  | UUID            | 配置标识（自动生成）             |
| `dataId`    | `String`  | —               | Nacos 配置 Data ID       |
| `group`     | `String`  | `DEFAULT_GROUP` | 配置分组                   |
| `refresh`   | `boolean` | `false`         | 是否支持动态刷新               |
| `namespace` | `String`  | —               | 命名空间（自动继承父级 namespace） |

---

## 多环境配置

### 环境枚举

本 Starter 通过 `EnvironmentEnum` 定义了三个环境：

```java
public enum EnvironmentEnum {
    dev,   // 开发环境
    test,  // 测试环境
    prod;  // 生产环境
}
```

每个环境自动关联对应的共享配置和扩展配置（见 [共享配置与扩展配置](#共享配置与扩展配置)）。

### 环境切换

```yaml
# application.yml
spring:
  profiles:
    active: dev  # 默认 dev 环境
```

```bash
# 命令行切换
java -jar app.jar --spring.profiles.active=test

# 环境变量切换
SPRING_PROFILES_ACTIVE=prod java -jar app.jar

# Maven Profile 切换
mvn clean package -Pprod
```

### 环境隔离

| 环境     | Nacos Namespace | 说明             |
|--------|-----------------|----------------|
| `dev`  | dev 命名空间        | 开发环境，配置可自由修改   |
| `test` | test 命名空间       | 测试环境，配置变更需审批   |
| `prod` | prod 命名空间       | 生产环境，配置变更需严格审批 |

---

## 共享配置与扩展配置

### 自动加载的配置文件

根据 `spring.profiles.active` 的值，Starter 自动从 Nacos 加载以下配置：

| 环境     | 共享配置                                   | 扩展配置                                         |
|--------|----------------------------------------|----------------------------------------------|
| `dev`  | `infinite-common.yml` (namespace=dev)  | `infinite-microservice.yml` (namespace=dev)  |
| `test` | `infinite-common.yml` (namespace=test) | `infinite-microservice.yml` (namespace=test) |
| `prod` | `infinite-common.yml` (namespace=prod) | `infinite-microservice.yml` (namespace=prod) |

### 共享配置 vs 扩展配置

| 类型       | Data ID                     | 用途                            | 加载顺序       |
|----------|-----------------------------|-------------------------------|------------|
| **共享配置** | `infinite-common.yml`       | 所有微服务共享的公共配置（数据源、Redis、公共开关等） | 先加载（优先级较低） |
| **扩展配置** | `infinite-microservice.yml` | 微服务通用配置（日志级别、通用拦截器等）          | 后加载（优先级较高） |

### 自定义共享/扩展配置

> ⚠️ **重要**：Spring Boot 3.x + Spring Cloud Alibaba 2023.0.x 中，`spring.cloud.nacos.config.shared-configs` 和
`extension-configs` 属性虽然可以声明，但**不会被自动加载**（`NacosConfigDataLoader` 和 `NacosPropertySourceLocator`
> 均不处理这两个属性）。
>
> 正确的做法是通过 `spring.config.import` 列表显式声明额外的 Nacos 配置文件。

#### 方式一：通过 spring.config.import 声明（推荐）

在 `application-{profile}.yml` 中，将自定义的配置文件添加到 `spring.config.import` 列表中：

```yaml
# application-dev.yml
spring:
  config:
    import:
      # 共享配置（由 EnvironmentEnum 自动加载，无需手动添加）
      - optional:nacos:infinite-common.yml?refresh-enabled=true&group=DEFAULT_GROUP&namespace=dev
      # 扩展配置（由 EnvironmentEnum 自动加载，无需手动添加）
      - optional:nacos:infinite-microservice.yml?refresh-enabled=true&group=DEFAULT_GROUP&namespace=dev
      # ↓↓↓ 以下是自定义的额外配置 ↓↓↓
      - optional:nacos:your-service-routes.yml?refresh-enabled=true&group=DEFAULT_GROUP&namespace=dev
      - optional:nacos:your-service-security.yml?refresh-enabled=false&group=DEFAULT_GROUP&namespace=dev
      - optional:nacos:infinite-redis.yml?refresh-enabled=true&group=DEFAULT_GROUP&namespace=dev
      # 应用主配置
      - optional:nacos:your-service-name.yaml?refresh-enabled=true&group=DEFAULT_GROUP&namespace=dev
```

**加载顺序**：列表从上到下加载，后者覆盖前者。建议将优先级低的配置放前面，优先级高的放后面。

**URL 参数说明**：

| 参数                | 说明            | 示例               |
|-------------------|---------------|------------------|
| `refresh-enabled` | 是否支持动态刷新      | `true` / `false` |
| `group`           | Nacos 配置分组    | `DEFAULT_GROUP`  |
| `namespace`       | 命名空间 ID（不是名称） | `dev`            |

#### 方式二：修改 EnvironmentEnum 枚举（代码级扩展）

如果某个配置文件需要所有微服务都加载，可以在 `EnvironmentEnum` 中添加：

```java
// EnvironmentEnum.java
public enum EnvironmentEnum {
    dev(new ConfigEnv[]{
            CommonExtConfigEnum.dev,
            CommonSharedConfigEnum.dev,
            CustomSharedConfigEnum.dev   // ← 新增
    }),
    // ...
};

// 新增枚举
public enum CustomSharedConfigEnum implements ConfigEnv {
    dev(NacosUtil.create("infinite-redis.yml", NacosConstant.ENV_DEV)),
    test(NacosUtil.create("infinite-redis.yml", NacosConstant.ENV_TEST)),
    prod(NacosUtil.create("infinite-redis.yml", NacosConstant.ENV_PROD)),
    ;

    private final CustomerNacosConfigProperties.Config sharedConfig;
    // ... getter 方法
}
```

此方式修改后，所有引入本 Starter 的微服务都会自动加载该配置，无需逐个在 `application.yml` 中声明。

---

## Nacos Data ID 规范

### 命名规则

| 配置类型  | Data ID 格式                                      | 示例                          |
|-------|-------------------------------------------------|-----------------------------|
| 应用主配置 | `{application-name}.{file-extension}`           | `infinite-gateway.yaml`     |
| 共享配置  | `infinite-common.yml`                           | 固定值                         |
| 扩展配置  | `infinite-microservice.yml`                     | 固定值                         |
| 环境覆盖  | `{application-name}-{profile}.{file-extension}` | `infinite-gateway-dev.yaml` |

### 支持的文件格式

| 格式         | 扩展名              | 说明        |
|------------|------------------|-----------|
| Properties | `.properties`    | 传统格式      |
| YAML       | `.yaml` / `.yml` | 推荐，支持层级结构 |
| JSON       | `.json`          | 结构化数据     |
| XML        | `.xml`           | 传统 XML 格式 |

> Data ID 必须包含文件扩展名后缀，否则加载时会抛出异常。

### Nacos 控制台配置示例

在 Nacos 控制台 → 配置管理 → 配置列表，选择对应命名空间（如 `dev`）：

#### infinite-common.yml（公共共享配置）

```yaml
# 所有微服务共享的公共配置
spring:
  datasource:
    url: jdbc:mysql://192.168.117.2:3306/infinite_dev?useSSL=false&characterEncoding=utf8
    username: root
    password: dev_password
  data:
    redis:
      host: 192.168.117.2
      port: 6379
      password: dev_redis_password

# 公共日志配置
logging:
  level:
    io.adana: DEBUG
```

#### infinite-microservice.yml（微服务扩展配置）

```yaml
# 微服务通用配置
management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus

server:
  tomcat:
    max-threads: 200
```

---

## 架构设计

### Spring Boot 3.x 适配

本 Starter 适配 Spring Boot 3.x 的配置加载机制：

| 机制            | 旧版（Spring Boot 2.x）                                  | 新版（Spring Boot 3.x）                                             |
|---------------|------------------------------------------------------|-----------------------------------------------------------------|
| **配置加载入口**    | `spring.factories` → `BootstrapConfiguration`        | `AutoConfiguration.imports` → `@Configuration`                  |
| **额外配置注入**    | `spring.factories` → `ApplicationContextInitializer` | `EnvironmentPostProcessor.imports` → `EnvironmentPostProcessor` |
| **Nacos 主配置** | `PropertySourceLocator`（bootstrap 上下文）               | `spring.config.import`（主上下文）                                    |
| **额外配置加载**    | `PropertySourceLocator` 子类                           | `NacosExtraConfigEnvironmentPostProcessor`                      |

---

## 源码结构

```
src/main/java/io/adana/infinite/framework/nacos/
├── config/                                    # Spring Boot 3.x 自动装配
│   ├── NacosConfigAutoConfiguration.java      # 自动配置类（注册 Bean）
│   ├── NacosExtraConfigEnvironmentPostProcessor.java  # 环境后处理器（加载额外配置）
│   └── NacosExtraConfigLoader.java            # 额外配置加载器
├── client/                                    # 配置源客户端
│   ├── CustomerNacosPropertySource.java       # 自定义 PropertySource
│   └── CustomerNacosPropertySourceBuilder.java # PropertySource 构建器
├── domain/                                    # 领域模型
│   ├── CustomerNacosConfigProperties.java     # 配置属性（核心）
│   ├── NacosConstant.java                     # 常量定义
│   └── SymbolConstant.java                    # 符号常量
├── enums/                                     # 枚举定义
│   ├── ConfigEnv.java                         # 配置环境接口
│   ├── ConfigFilePatternEnum.java             # 配置文件格式枚举
│   └── EnvironmentEnum.java                   # 环境枚举（dev/test/prod）
├── factory/                                   # 工厂类
│   ├── CustomerNacosConfigFactory.java        # 配置服务工厂
│   └── CustomerNacosFactory.java              # Nacos 工厂
├── repository/                                # 配置源仓库
│   └── CustomerNacosPropertySourceRepository.java # PropertySource 缓存
├── service/                                   # 配置服务
│   ├── CustomerNacosConfigService.java        # 配置服务接口
│   └── impl/
│       └── CustomerConfigServiceImpl.java     # 配置服务实现（扩展 Nacos Client）
└── util/
    └── NacosUtil.java                         # 工具类（创建 Config 对象）

src/main/resources/
└── META-INF/spring/
    ├── org.springframework.boot.autoconfigure.AutoConfiguration.imports
    └── org.springframework.boot.env.EnvironmentPostProcessor.imports
```

---

## 核心类说明

### NacosConfigAutoConfiguration

Spring Boot 3.x 自动配置类。

- 注册 `CustomerNacosConfigProperties` Bean
- 注册 `NacosExtraConfigLoader` Bean
- 通过 `@ConditionalOnProperty(name = "spring.cloud.nacos.config.enabled", matchIfMissing = true)` 控制启用

### NacosExtraConfigEnvironmentPostProcessor

Spring Boot 3.x `EnvironmentPostProcessor`。

- 在 Spring 上下文构建前执行
- 从 `Environment` 读取 `spring.profiles.active`、`spring.cloud.nacos.config.*` 等属性
- 手动构建 `CustomerNacosConfigProperties` 并调用 `envConfigInit()`
- 通过 `NacosExtraConfigLoader` 加载共享/扩展配置
- 将加载结果注入到 `Environment` 中

### CustomerNacosConfigProperties

核心配置属性类，支持两种初始化方式：

1. **Spring 容器注入** — 通过 `NacosConfigAutoConfiguration` 创建 Bean，`@Value` 自动注入
2. **EnvironmentPostProcessor 手动构建** — 在 Spring 容器未就绪时，通过 setter 手动赋值

```java
// 支持 String 和 EnvironmentEnum 两种赋值方式
public void setEnv(String env) {         // 兼容 @Value 注入
    this.env = EnvironmentEnum.valueOf(env);
}

public void setEnv(EnvironmentEnum env) { // 兼容手动赋值
    this.env = env;
}
```

### CustomerConfigServiceImpl

自定义 Nacos `ConfigService` 实现，继承 `com.alibaba.nacos.api.config.ConfigService`。

**核心扩展**：在 `getConfig`、`publishConfig`、`removeConfig` 等方法中增加了 `namespace` 参数，支持按命名空间获取/操作配置。

**底层依赖**（nacos-client 2.4.2 API，全部兼容）：

| API                                        | 用途                   |
|--------------------------------------------|----------------------|
| `NacosClientProperties.PROTOTYPE.derive()` | 从 Properties 派生客户端配置 |
| `ValidatorUtils.checkInitParam()`          | 校验初始化参数              |
| `InitUtils.initNamespaceForNaming()`       | 初始化命名空间              |
| `ConfigFilterChainManager`                 | 配置过滤器链               |
| `ServerListManager`                        | Nacos 服务器列表管理        |
| `ClientWorker`                             | 配置客户端工作线程            |
| `ServerHttpAgent`                          | HTTP 代理              |
| `LocalConfigInfoProcessor`                 | 本地配置快照（故障回退）         |
| `LocalEncryptedDataKeyProcessor`           | 加密数据密钥处理             |

### NacosExtraConfigLoader

额外配置加载器，负责从 Nacos 加载共享配置和扩展配置。

- 使用 `CustomerNacosPropertySourceBuilder` 构建每个配置的 `PropertySource`
- 支持自动继承 `CustomerNacosConfigProperties.namespace`
- 加载结果以 `CompositePropertySource` 形式返回

### CustomerNacosPropertySourceBuilder

配置文件构建器，支持五种格式解析：

1. **Properties** — 使用 `java.util.Properties` 解析
2. **YAML/YML** — 使用 `YamlMapFactoryBean` 解析，自动展平为 Map
3. **JSON** — 使用 `ObjectMapper` 解析，自动展平
4. **XML** — 使用 `DocumentBuilder` 解析，递归解析节点

### EnvironmentEnum

环境枚举，定义了每个环境自动加载的配置：

```java
public enum EnvironmentEnum {
    dev(new ConfigEnv[]{CommonExtConfigEnum.dev, CommonSharedConfigEnum.dev}),
    test(new ConfigEnv[]{CommonExtConfigEnum.test, CommonSharedConfigEnum.test}),
    prod(new ConfigEnv[]{CommonExtConfigEnum.prod, CommonSharedConfigEnum.prod});
}
```

每个环境的配置文件定义在 `NacosConstant` 中：

| 常量                          | 值                           | 说明           |
|-----------------------------|-----------------------------|--------------|
| `COMMON_EXT_CONFIG_NAME`    | `infinite-microservice.yml` | 扩展配置 Data ID |
| `COMMON_SHARED_CONFIG_NAME` | `infinite-common.yml`       | 共享配置 Data ID |

---

## 常见问题

### Q: 启动报 "No spring.config.import property has been defined"

**原因**：Spring Cloud Alibaba 2023.x 要求在 `application.yml` 中通过 `spring.config.import` 声明 Nacos 配置源。

**解决**：在 `application.yml` 中添加：

```yaml
spring:
  config:
    import: optional:nacos:your-service.yaml?refresh-enabled=true&group=DEFAULT_GROUP&namespace=${spring.profiles.active:dev}
```

> 注意：`spring.config.import` 是 `spring:` 的直接子属性，**不是** `spring.cloud.config.import`。

### Q: Gateway（WebFlux）能否使用此 Starter？

可以，但需要注意：

- Gateway 不依赖 `infinite-spring-boot-starter-web`（Servlet），本 Starter 已移除该依赖
- Gateway 的 Nacos 主配置使用 `spring.config.import` 加载
- Gateway 需要额外引入 `spring-cloud-alibaba-sentinel-gateway` 处理 Sentinel

### Q: 如何让共享配置支持动态刷新？

默认共享配置和扩展配置不支持动态刷新。有两种方式开启：

**方式一：通过 EnvironmentEnum（自动生效）**

修改 `EnvironmentEnum` 中对应环境的 `Config` 的 `refresh` 属性为 `true`。

### Q: 如何添加自定义的额外配置？

**方式一：通过 `spring.config.import`（推荐）**

在 `application-{profile}.yml` 中添加额外的 Nacos 配置到 import 列表：

```yaml
spring:
  config:
    import:
      - optional:nacos:my-custom-config.yml?refresh-enabled=true&group=DEFAULT_GROUP&namespace=${spring.profiles.active:dev}
```

**方式二：修改 `EnvironmentEnum` 枚举**

如果需要所有微服务都加载，在 `EnvironmentEnum` 中添加新的 `ConfigEnv` 实现。

> ⚠️ `spring.cloud.nacos.config.shared-configs` 和 `extension-configs` 在 Spring Boot 3.x 中不会被自动加载，请勿使用。

### Q: 配置加载顺序如何控制？

加载顺序由以下因素决定：

1. `spring.config.import` 列表中从上到下加载（后者覆盖前者）
2. `EnvironmentPostProcessor` 中，共享配置先加载，扩展配置后加载
3. 同一属性，后加载的配置覆盖先加载的

### Q: 如何禁用 Nacos 配置？

```yaml
spring:
  cloud:
    nacos:
      config:
        enabled: false
```

此属性同时控制 `spring.config.import` 的 Nacos 加载和本 Starter 的额外配置加载。

### Q: 共享/扩展配置加载失败会影响启动吗？

不会。`EnvironmentPostProcessor` 中对每个配置的加载都做了异常捕获：

```java
try{
        // 加载配置
        }catch(Exception e){
        log.

warn("[NacosExtraConfig] Failed to load config: dataId={}, error={}",dataId, e.getMessage());
        }
```

加载失败的配置会被跳过，不会阻断应用启动。

### Q: 与 spring-cloud-starter-alibaba-nacos-config 的关系？

本 Starter **包含** `spring-cloud-starter-alibaba-nacos-config`，在其基础上增加了：

- 多环境共享/扩展配置的自动加载
- 自定义 `ConfigService` 实现（支持 namespace 参数）
- `EnvironmentEnum` 环境枚举驱动

不需要重复引入 `spring-cloud-starter-alibaba-nacos-config`。
