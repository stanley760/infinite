# infinite-spring-boot-starter-cache

## 分布式缓存框架

一个功能强大、易于使用的分布式缓存框架，提供统一的API访问Cache，并可通过注解创建并配置Cache实例。

### 模块架构

```
infinite-spring-boot-starter-cache (parent)
├── infinite-cache-anno                            — cache 注解、切面配置(proxy,aspect)
├── infinite-cache-core                            — 核心：CacheBuilder、CacheConfig、CacheManager、CacheProxy、CacheProxyFactory
├── infinite-cache-common                          — 配置、Caffeine/LinkedHashMap本地缓存
├── infinite-spring-boot-starter-cache-jedis       — Jedis 客户端实现
├── infinite-spring-boot-starter-cache-lettuce     — Lettuce 客户端实现
├── infinite-spring-boot-starter-cache-redisson    — Redisson 客户端实现
└── infinite-spring-boot-starter-cache-springdata  — Spring Data Redis 实现
```

### 核心特性

- [x] 提供统一的API访问Cache，并可通过注解创建并配置Cache实例
- [x] 通过注解实现声明式的方法缓存，支持TTL和两级缓存
- [x] 增加了对 Jedis 客户端的支持
- [x] 增加了对 Lettuce 客户端的支持
- [x] 增加了对 Spring Data Redis 的支持
- [x] 增加了对 Redisson 客户端的支持
- [x] 分布式多级缓存场景，缓存更新后，自动让所有的local cache失效
- [x] 支持异步Cache API
- [x] 缓存指标监控
- [x] 增加了对不同类型缓存对应的锁实现，保证缓存的每个操作都是线程安全的
- [x] 集成Hazelcast 缓存实例页面管理, 提供缓存实例的增删改查，业务缓存管理权限控制

### 开发计划

- [ ] 需要剥离jedis和lettuce的依赖(lettuce直接使用spring-data-redis)
- [x] 抽象Cache基本的操作,公共配置代码，差异化在单独实现(避免jetcache的多层继承结构，导致代码耦合过高)
- [ ] 公用caffeine、jedis、lettuce、redisson等config,尽可能抽象出相同的配置代码逻辑
- [ ] 添加对@Cacheable、@CachePut、@CacheEvict等注解的支持
- [ ] 添加英文文档

## 快速开始

### 1. 添加依赖

#### 客户端依赖（按需选择其一或多个）

```xml
         <!-- Jedis 客户端 -->
<dependency>
    <groupId>io.adana.infinite</groupId>
    <artifactId>infinite-spring-boot-starter-cache-jedis</artifactId>
    <version>1.0.0</version>
</dependency>

        <!-- Lettuce 客户端 -->
<dependency>
<groupId>io.adana.infinite</groupId>
<artifactId>infinite-spring-boot-starter-cache-lettuce</artifactId>
<version>1.0.0</version>
</dependency>

        <!-- Redisson 客户端 -->
<dependency>
<groupId>io.adana.infinite</groupId>
<artifactId>infinite-spring-boot-starter-cache-redisson</artifactId>
<version>1.0.0</version>
</dependency>

        <!-- Spring Data Redis -->
<dependency>
<groupId>io.adana.infinite</groupId>
<artifactId>infinite-spring-boot-starter-cache-springdata</artifactId>
<version>1.0.0</version>
</dependency>
```

### 2. 启用缓存

在Spring Boot应用启动类上添加 `@annotation.EnableMethodCache` 注解：

```java
import annotation.annotation.EnableMethodCache;

@SpringBootApplication
@annotation.EnableMethodCache(basePackages = "com.example.service")
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
```

`@annotation.EnableMethodCache` 支持以下参数：

| 参数                 | 类型         | 默认值                 | 说明                       |
|--------------------|------------|---------------------|--------------------------|
| `basePackages`     | String[]   | -                   | 需要扫描缓存注解的基础包路径（必填）       |
| `proxyTargetClass` | boolean    | `false`             | 是否使用CGLIB代理（基于子类）        |
| `mode`             | AdviceMode | `PROXY`             | 代理模式：`PROXY` 或 `ASPECTJ` |
| `order`            | int        | `LOWEST_PRECEDENCE` | 切面执行顺序                   |

### 3. 配置缓存

#### YAML配置

##### 基础配置

```yaml
infinite:
  cache:
    statIntervalMinutes: 10     # 统计间隔，单位：分钟
    penetrationProtect: false   # 全局缓存穿透保护
    enableMethodCache: true     # 是否启用方法缓存
    hiddenPackages: # 隐藏包名（统计信息显示时使用）
      - com.example
```

##### 本地缓存配置（Caffeine）

```yaml
infinite:
  cache:
    local:
      default: # 缓存组名称
        type: caffeine          # 本地缓存类型：caffeine / linkedHashMap
        limit: 100              # 最大元素数量
        keyConvertor: fastjson  # key转换器：fastjson / fastjson2 / jackson / none
        expireAfterWrite: 1000  # 写入后过期时间（毫秒）
        expireAfterAccess: 5000 # 访问后过期时间（毫秒）
```

##### 本地缓存配置（LinkedHashMap）

```yaml
infinite:
  cache:
    local:
      default:
        type: linkedHashMap
        limit: 100
        expireAfterWrite: 1000
        expireAfterAccess: 5000
```

##### Jedis 远程缓存配置（单机）

```yaml
infinite:
  cache:
    remote:
      default:
        type: jedis
        keyPrefix: defaultKeyPrefix
        keyConvertor: fastjson
        valueEncode: java        # 序列化策略：java / kryo / kryo5 / fastjson / fastjson2
        valueDecode: java
        expireAfterWrite: 1000
        expireAfterAccess: 5000
        broadcastChannel: projectA
        host: ${redis.host}
        port: ${redis.port}
        password: ${redis.password}
        timeout: 2000
        connectionTimeout: 2000
        soTimeout: 2000
        database: 0
        poolConfig:
          minIdle: 5
          maxIdle: 20
          maxTotal: 50
```

##### Jedis 远程缓存配置（Sentinel）

```yaml
infinite:
  cache:
    remote:
      default:
        type: jedis
        keyPrefix: defaultKeyPrefix
        broadcastChannel: projectA
        sentinels: 127.0.0.1:26379,127.0.0.1:26380
        masterName: mymaster
        password: ${redis.password}
        connectionTimeout: 2000
        sentinelConnectionTimeout: 2000
        poolConfig:
          minIdle: 5
          maxIdle: 20
          maxTotal: 50
```

##### Jedis 远程缓存配置（Cluster）

```yaml
infinite:
  cache:
    remote:
      default:
        type: jedis
        keyPrefix: defaultKeyPrefix
        broadcastChannel: projectA
        cluster:
          node1: 127.0.0.1:7001
          node2: 127.0.0.1:7002
          node3: 127.0.0.1:7003
        password: ${redis.password}
        connectionTimeout: 2000
        maxAttempt: 5
        poolConfig:
          minIdle: 5
          maxIdle: 20
          maxTotal: 50
```

##### Lettuce 远程缓存配置

```yaml
infinite:
  cache:
    remote:
      default:
        type: lettuce
        keyPrefix: defaultKeyPrefix
        keyConvertor: fastjson
        valueEncode: java
        valueDecode: java
        expireAfterWrite: 1000
        broadcastChannel: projectA
        uri:
          uri1: redis://127.0.0.1:6379
        # mode: Cluster                # 集群模式时设为 Cluster
        # readFrom: SLAVE              # 读取偏好：MASTER / SLAVE / MASTER_PREFERRED / NEAREST
        asyncResultTimeoutInMillis: 3000  # 异步操作超时（毫秒）
        enablePeriodicRefresh: 60         # 集群拓扑刷新周期（秒，Cluster模式）
        enableAllAdaptiveRefreshTriggers: true
```

##### Lettuce 集群模式配置

```yaml
infinite:
  cache:
    remote:
      default:
        type: lettuce
        keyPrefix: defaultKeyPrefix
        broadcastChannel: projectA
        mode: Cluster
        uri:
          uri1: redis://127.0.0.1:7001
          uri2: redis://127.0.0.1:7002
          uri3: redis://127.0.0.1:7003
        readFrom: MASTER_PREFERRED
```

##### Redisson 远程缓存配置

```yaml
infinite:
  cache:
    remote:
      default:
        type: redisson
        keyPrefix: defaultKeyPrefix
        keyConvertor: fastjson
        valueEncode: java
        valueDecode: java
        expireAfterWrite: 1000
        broadcastChannel: projectA
        # redissonClient: myRedissonClient   # 可选，当容器中存在多个 RedissonClient 时指定Bean名称
```

> **注意**：Redisson 模式需要在 Spring 容器中预先配置好 `RedissonClient` Bean。框架会自动从容器中获取。

##### Spring Data Redis 远程缓存配置

```yaml
infinite:
  cache:
    remote:
      default:
        type: springdata
        keyPrefix: defaultKeyPrefix
        keyConvertor: fastjson
        valueEncode: java
        valueDecode: java
        expireAfterWrite: 1000
        broadcastChannel: projectA
        # connectionFactory: myRedisConnectionFactory   # 可选，当容器中存在多个 RedisConnectionFactory 时指定Bean名称
```

> **注意**：Spring Data Redis 模式需要在 Spring 容器中预先配置好 `RedisConnectionFactory` Bean（如通过
`spring-boot-starter-data-redis` 自动配置）。框架会自动从容器中获取。

##### YAML配置属性参考

| 属性                  | 说明          | 可选值                                                                          |
|---------------------|-------------|------------------------------------------------------------------------------|
| `type`              | 缓存实现类型      | `caffeine`、`linkedHashMap`（本地）；`jedis`、`lettuce`、`redisson`、`springdata`（远程） |
| `keyConvertor`      | Key转换器      | `fastjson`、`fastjson2`、`jackson`、`none`                                      |
| `valueEncode`       | 值编码策略       | `java`、`kryo`、`kryo5`、`fastjson`、`fastjson2`                                 |
| `valueDecode`       | 值解码策略       | 同 `valueEncode`                                                              |
| `expireAfterWrite`  | 写入后过期时间（毫秒） | 正整数                                                                          |
| `expireAfterAccess` | 访问后过期时间（毫秒） | 正整数                                                                          |
| `limit`             | 本地缓存最大元素数量  | 正整数，默认100                                                                    |
| `broadcastChannel`  | 缓存广播频道      | 字符串                                                                          |

### 4. 使用缓存注解

```java

@Service
public class UserService {

    @annotation.Cached(name = "user", expire = 30)
    public User getUserById(Long userId) {
        return userRepository.findById(userId);
    }

    @annotation.CacheUpdate(name = "user", key = "'user:' + #user.id", value = "#user")
    public User updateUser(User user) {
        return userRepository.save(user);
    }

    @annotation.CacheInvalidate(name = "user", key = "'user:' + #userId")
    public void deleteUser(Long userId) {
        userRepository.deleteById(userId);
    }
}
```

## 核心注解

### @annotation.Cached - 缓存查询结果

在方法上使用 `@annotation.Cached` 注解，自动缓存方法的返回值。

#### 参数说明

| 参数               | 类型        | 默认值                 | 说明                                                 |
|------------------|-----------|---------------------|----------------------------------------------------|
| `name`           | String    | `$$undefined$$`     | 缓存实例名称，未指定时自动生成                                    |
| `group`          | String    | `"default"`         | 缓存组名称                                              |
| `cacheType`      | CacheType | `REMOTE`            | 缓存类型：`LOCAL`、`REMOTE`、`MIXED`                      |
| `expire`         | int       | `Integer.MIN_VALUE` | 缓存过期时间，未指定时使用全局配置                                  |
| `timeUnit`       | TimeUnit  | `SECONDS`           | 过期时间单位                                             |
| `localExpire`    | int       | `Integer.MIN_VALUE` | 本地缓存过期时间（仅 cacheType=MIXED 时有效），未指定时使用 expire      |
| `localLimit`     | int       | `Integer.MIN_VALUE` | 本地缓存最大元素数量，未指定时使用全局配置                              |
| `syncLocal`      | boolean   | `false`             | 是否同步本地缓存（MIXED模式下，缓存更新后广播使其他节点本地缓存失效）              |
| `serialPolicy`   | String    | `$$undefined$$`     | 序列化策略：`JAVA`、`KRYO`、`KRYO5`、`FASTJSON`、`FASTJSON2` |
| `keyConvertor`   | String    | `$$undefined$$`     | key转换器：`FASTJSON`、`FASTJSON2`、`JACKSON`、`NONE`     |
| `key`            | String    | `$$undefined$$`     | 自定义key表达式，未指定时使用所有方法参数生成                           |
| `cacheNullValue` | boolean   | `false`             | 是否缓存null值                                          |
| `enabled`        | boolean   | `true`              | 是否启用缓存。设为false时可通过 `@annotation.EnableCache` 临时启用  |
| `condition`      | String    | `$$undefined$$`     | 缓存条件表达式，评估结果为false时不使用缓存（方法调用前评估）                  |
| `postCondition`  | String    | `$$undefined$$`     | 缓存更新条件表达式，评估结果为false时放弃更新缓存（方法调用后评估，可引用 `#result`） |

#### 使用示例

```java
// 基本用法
@annotation.Cached(name = "user", key = "'user:' + #userId")
public User getUserById(Long userId) {
    return userRepository.findById(userId);
}

// 多级缓存 + 本地缓存同步
@annotation.Cached(
        name = "product",
        cacheType = CacheType.MIXED,
        expire = 3600,
        localExpire = 600,
        syncLocal = true
)
public Product getProductById(Long productId) {
    return productRepository.findById(productId);
}

// 条件缓存
@annotation.Cached(
        name = "user",
        key = "'user:' + #userId",
        expire = 1800,
        condition = "#userId != null",
        postCondition = "#result != null"
)
public User getUserById(Long userId) {
    return userRepository.findById(userId);
}

// 缓存null值防止穿透
@annotation.Cached(name = "user", key = "'user:' + #userId", cacheNullValue = true)
public User getUserById(Long userId) {
    return userRepository.findById(userId);
}
```

### @annotation.CacheUpdate - 更新缓存

当方法执行成功后，将返回值更新到缓存中。

#### 参数说明

| 参数          | 类型      | 默认值             | 说明                                |
|-------------|---------|-----------------|-----------------------------------|
| `name`      | String  | -               | 要更新的缓存实例名称（必填）                    |
| `group`     | String  | `"default"`     | 缓存组名称                             |
| `key`       | String  | `$$undefined$$` | 缓存key表达式                          |
| `value`     | String  | -               | 缓存值表达式（必填）                        |
| `condition` | String  | `$$undefined$$` | 更新条件表达式（方法调用后评估，可引用 `#result`）    |
| `multi`     | boolean | `false`         | 是否批量更新（key和value均为数组/Iterable时生效） |

#### 使用示例

```java

@annotation.CacheUpdate(
        name = "user",
        key = "'user:' + #user.id",
        value = "#user"
)
public User updateUser(User user) {
    return userRepository.save(user);
}

// 带条件的更新
@annotation.CacheUpdate(
        name = "user",
        key = "'user:' + #result.id",
        value = "#result",
        condition = "#result != null"
)
public User updateUser(User user) {
    return userRepository.save(user);
}
```

### @annotation.CacheInvalidate - 使缓存失效

当方法执行成功后，使指定的缓存失效。支持 `@Repeatable`，可在同一方法上使用多个 `@annotation.CacheInvalidate`。

#### 参数说明

| 参数          | 类型      | 默认值             | 说明                             |
|-------------|---------|-----------------|--------------------------------|
| `name`      | String  | -               | 要失效的缓存实例名称（必填）                 |
| `group`     | String  | `"default"`     | 缓存组名称                          |
| `key`       | String  | `$$undefined$$` | 缓存key表达式                       |
| `condition` | String  | `$$undefined$$` | 失效条件表达式（方法调用后评估，可引用 `#result`） |
| `multi`     | boolean | `false`         | 是否批量失效（key为数组/Iterable时生效）     |

#### 使用示例

```java

@annotation.CacheInvalidate(name = "user", key = "'user:' + #userId")
public void deleteUser(Long userId) {
    userRepository.deleteById(userId);
}

// 批量失效
@annotation.CacheInvalidate(name = "user", key = "'user:' + #userId", multi = true)
public void deleteUsers(List<Long> userIds) {
    userRepository.deleteAllById(userIds);
}

// 多个失效注解
@annotation.CacheInvalidate(name = "user", key = "'user:' + #userId")
@annotation.CacheInvalidate(name = "userList", key = "'users:*'")
public void deleteUser(Long userId) {
    userRepository.deleteById(userId);
}
```

### @annotation.CacheRefresh - 缓存刷新

定时刷新缓存，避免缓存过期时的大量请求穿透。需要与 `@annotation.Cached` 配合使用，且需要配置 `CacheLoader`。

#### 参数说明

| 参数                             | 类型       | 默认值                 | 说明                       |
|--------------------------------|----------|---------------------|--------------------------|
| `refresh`                      | int      | -                   | 刷新间隔时间（必填）               |
| `timeUnit`                     | TimeUnit | `SECONDS`           | 时间单位                     |
| `expireRefreshAfterLastAccess` | int      | `Integer.MIN_VALUE` | 最后访问后停止刷新的时间，超时后自动停止刷新任务 |
| `refreshLockTimeout`           | int      | `Integer.MIN_VALUE` | 刷新锁超时时间（远程缓存刷新时使用分布式锁）   |

#### 使用示例

```java

@annotation.Cached(name = "config", expire = 3600)
@annotation.CacheRefresh(refresh = 1800, timeUnit = TimeUnit.SECONDS)
public SystemConfig getSystemConfig() {
    return configRepository.findLatest();
}

// 带停止条件的刷新
@annotation.Cached(name = "hotData", expire = 600)
@annotation.CacheRefresh(
        refresh = 300,
        expireRefreshAfterLastAccess = 3600,
        refreshLockTimeout = 5000
)
public List<HotItem> getHotItems() {
    return itemRepository.findHotItems();
}
```

### @annotation.CachePenetrationProtect - 缓存穿透保护

防止缓存穿透，当查询不存在的数据时，通过加锁保护后端数据源，同一时刻只有一个线程去加载数据。

#### 参数说明

| 参数         | 类型       | 默认值                 | 说明         |
|------------|----------|---------------------|------------|
| `value`    | boolean  | `true`              | 是否启用缓存穿透保护 |
| `timeout`  | int      | `Integer.MIN_VALUE` | 保护超时时间     |
| `timeUnit` | TimeUnit | `SECONDS`           | 超时时间单位     |

#### 使用示例

```java

@annotation.Cached(name = "user", expire = 300)
@annotation.CachePenetrationProtect(value = true, timeout = 5)
public User getUserById(Long userId) {
    return userRepository.findById(userId);
}
```

### @annotation.EnableCache - 临时启用缓存

当 `@annotation.Cached` 的 `enabled` 设为 `false` 时，可通过 `@annotation.EnableCache` 临时启用缓存。

```java
// 全局禁用缓存
@annotation.Cached(name = "user", enabled = false)
public User getUserById(Long userId) {
    return userRepository.findById(userId);
}

// 在特定场景下临时启用
@annotation.EnableCache
public void processWithCache() {
    // 此方法内部调用 enabled=false 的缓存方法时，缓存将生效
}
```

## 编程式缓存使用

### Cache 接口 API 参考

`Cache<K, V>` 是所有缓存实例的顶层接口，提供了完整的缓存操作方法：

#### 基本操作

| 方法                                                                           | 返回值         | 说明               |
|------------------------------------------------------------------------------|-------------|------------------|
| `get(K key)`                                                                 | `V`         | 获取缓存值，不存在返回 null |
| `getAll(Set<? extends K> keys)`                                              | `Map<K, V>` | 批量获取             |
| `put(K key, V value)`                                                        | `void`      | 写入缓存（使用默认过期时间）   |
| `put(K key, V value, long expireAfterWrite, TimeUnit)`                       | `void`      | 写入缓存（指定过期时间）     |
| `putAll(Map<? extends K, ? extends V> map)`                                  | `void`      | 批量写入（使用默认过期时间）   |
| `putAll(Map<? extends K, ? extends V> map, long expireAfterWrite, TimeUnit)` | `void`      | 批量写入（指定过期时间）     |
| `putIfAbsent(K key, V value)`                                                | `boolean`   | 不存在时写入，成功返回 true |
| `putIfAbsent(K key, V value, long expireAfterWrite, TimeUnit)`               | `boolean`   | 不存在时写入（指定过期时间）   |
| `evict(K key)`                                                               | `boolean`   | 删除缓存，成功返回 true   |
| `evictAll(Set<? extends K> keys)`                                            | `void`      | 批量删除             |

#### 高级操作

| 方法                                                                                                       | 返回值                 | 说明                                     |
|----------------------------------------------------------------------------------------------------------|---------------------|----------------------------------------|
| `computeIfAbsent(K key, Function<K, V> loader)`                                                          | `V`                 | 不存在时加载并缓存（使用默认cacheNullValue）          |
| `computeIfAbsent(K key, Function<K, V> loader, boolean cacheNullValue)`                                  | `V`                 | 不存在时加载并缓存（指定是否缓存null）                  |
| `computeIfAbsent(K key, Function<K, V> loader, boolean cacheNullValue, long expireAfterWrite, TimeUnit)` | `V`                 | 不存在时加载并缓存（指定过期时间）                      |
| `tryLock(K key, long expire, TimeUnit)`                                                                  | `AutoReleaseLock`   | 获取分布式锁，失败返回 null。支持 try-with-resources |
| `tryLockAndRun(K key, long expire, TimeUnit, Runnable action)`                                           | `boolean`           | 获取锁并执行操作，执行成功返回 true                   |
| `evalLuaScript(String script, K key, Object... args)`                                                    | `Object`            | 执行 Lua 脚本（仅远程缓存支持）                     |
| `unwrap(Class<T> clazz)`                                                                                 | `T`                 | 获取底层缓存实现实例                             |
| `close()`                                                                                                | `void`              | 关闭缓存并释放资源                              |
| `config()`                                                                                               | `CacheConfig<K, V>` | 获取缓存配置                                 |

#### Wrapper 方法（带详细返回信息）

| 方法                                                            | 返回值                  | 说明                                                 |
|---------------------------------------------------------------|----------------------|----------------------------------------------------|
| `getWrapper(K key)`                                           | `CacheGetResp<V>`    | 获取缓存值，包含结果码（SUCCESS / NOT_EXISTS / EXPIRED / FAIL） |
| `getAllWrapper(Set<? extends K> keys)`                        | `MultiGetResp<K, V>` | 批量获取，包含每key的详细结果                                   |
| `putWrapper(K key, V value, long expireAfterWrite, TimeUnit)` | `CacheResp`          | 写入缓存，包含结果码                                         |
| `putAllWrapper(Map, long, TimeUnit)`                          | `CacheResp`          | 批量写入，包含结果码                                         |
| `evictWrapper(K key)`                                         | `CacheResp`          | 删除缓存，包含结果码                                         |
| `evictAllWrapper(Set<? extends K> keys)`                      | `CacheResp`          | 批量删除，包含结果码                                         |
| `putIfAbsentWrapper(K key, V value, long, TimeUnit)`          | `CacheResp`          | 不存在时写入，包含结果码                                       |

### 1. 使用 CacheManager

`CacheManager` 是缓存实例的统一管理入口，支持通过 `QuickJavaConfig` 编程式创建缓存实例。

#### CacheManager 接口方法

| 方法                                                      | 说明            |
|---------------------------------------------------------|---------------|
| `getCache(String cacheName)`                            | 从默认组获取缓存实例    |
| `getCache(String group, String cacheName)`              | 从指定组获取缓存实例    |
| `putCache(String cacheName, Cache cache)`               | 向默认组放入缓存实例    |
| `putCache(String group, String cacheName, Cache cache)` | 向指定组放入缓存实例    |
| `getOrCreateCache(QuickJavaConfig config)`              | 创建或获取缓存实例（推荐） |
| `getBroadcastManager(String groupName)`                 | 获取广播管理器       |
| `putBroadcastManager(BroadcastManager)`                 | 放入广播管理器       |

#### QuickJavaConfig 参数说明

| 参数                          | 类型            | 默认值         | 说明                          |
|-----------------------------|---------------|-------------|-----------------------------|
| `groupName`                 | String        | `"default"` | 缓存组名称                       |
| `name`                      | String        | -           | 缓存实例名称                      |
| `expire`                    | Duration      | -           | 过期时间                        |
| `localExpire`               | Duration      | -           | 本地缓存过期时间                    |
| `localLimit`                | Integer       | -           | 本地缓存最大元素数量                  |
| `cacheType`                 | CacheType     | -           | 缓存类型：LOCAL / REMOTE / MIXED |
| `syncLocal`                 | Boolean       | -           | 是否同步本地缓存                    |
| `keyConvertor`              | Function      | -           | Key转换器                      |
| `valueEncoder`              | Function      | -           | 值编码器                        |
| `valueDecoder`              | Function      | -           | 值解码器                        |
| `cacheNullValue`            | Boolean       | -           | 是否缓存null值                   |
| `penetrationProtect`        | Boolean       | -           | 是否启用穿透保护                    |
| `penetrationProtectTimeout` | Duration      | -           | 穿透保护超时                      |
| `refreshPolicy`             | RefreshPolicy | -           | 刷新策略                        |
| `loader`                    | CacheLoader   | -           | 缓存加载器                       |

#### 使用示例

```java

@Service
public class ProductService {

    @Autowired
    private CacheManager<String, Object> cacheManager;

    public Product getProduct(Long productId) {
        Cache<String, Object> cache = cacheManager.getOrCreateCache(
                QuickJavaConfig.newBuilder("product")
                        .groupName("default")
                        .cacheType(CacheType.REMOTE)
                        .expire(Duration.ofHours(1))
                        .build()
        );

        return (Product) cache.get("product:" + productId);
    }

    // 带 CacheLoader 的使用
    public Product getProductWithLoader(Long productId) {
        Cache<String, Object> cache = cacheManager.getOrCreateCache(
                QuickJavaConfig.newBuilder("productLoader")
                        .cacheType(CacheType.REMOTE)
                        .expire(Duration.ofMinutes(30))
                        .cacheNullValue(true)
                        .build()
        );

        return (Product) cache.computeIfAbsent("product:" + productId, key -> {
            return productRepository.findById(productId);
        });
    }
}
```

### 2. 使用 JavaConfig 配置缓存

JavaConfig 方式通过 Builder 模式创建缓存实例，适合需要精细控制缓存配置的场景。

#### Builder 继承体系

```
CacheBuilder (接口)
  └── AbstractCacheBuilder (抽象类，提供通用配置方法)
        ├── EmbeddedCacheBuilder        — 本地缓存 Builder
        ├── MultiLevelCacheBuilder      — 多级缓存 Builder
        └── ExternalCacheBuilder        — 远程缓存 Builder (抽象类，提供远程通用配置方法)
              ├── JedisCacheBuilder           — Jedis 实现
              ├── LettuceRedisCacheBuilder     — Lettuce 实现
              ├── RedissonCacheBuilder         — Redisson 实现
              └── RedisSpringDataCacheBuilder  — Spring Data Redis 实现
```

#### AbstractCacheBuilder 通用配置方法（所有 Builder 共享）

| 方法                                       | 说明                      |
|------------------------------------------|-------------------------|
| `expireAfterWrite(long, TimeUnit)`       | 写入后过期时间                 |
| `expireAfterAccess(long, TimeUnit)`      | 访问后过期时间                 |
| `keyConvertor(Function<Object, Object>)` | Key转换器                  |
| `addMonitor(CacheMonitor)`               | 添加监控器                   |
| `cacheNullValue(boolean)`                | 是否缓存null值               |
| `loader(CacheLoader)`                    | 设置缓存加载器，启用 LoadingCache |
| `refreshPolicy(RefreshPolicy)`           | 设置刷新策略，启用 RefreshCache  |
| `cachePenetrateProtect(boolean)`         | 是否启用穿透保护                |
| `buildCache()`                           | 构建缓存实例                  |

#### ExternalCacheBuilder 远程缓存通用配置方法

所有远程缓存 Builder（Jedis / Lettuce / Redisson / SpringData）继承自 `ExternalCacheBuilder`，共享以下方法：

| 方法                                       | 说明                   |
|------------------------------------------|----------------------|
| `keyPrefix(String)`                      | key 前缀               |
| `keyPrefixSupplier(Supplier<String>)`    | 动态 key 前缀（适用于多租户等场景） |
| `valueEncoder(Function<Object, byte[]>)` | 值编码器                 |
| `valueDecoder(Function<byte[], Object>)` | 值解码器                 |
| `broadcastChannel(String)`               | 广播频道（用于多级缓存同步）       |

---

#### 2.1 本地缓存配置 — EmbeddedCacheBuilder

`EmbeddedCacheBuilder` 继承自 `AbstractCacheBuilder`，用于创建本地缓存实例。

**特有方法：**

| 方法                    | 说明                             |
|-----------------------|--------------------------------|
| `withCaffeine()`      | 使用 Caffeine 作为本地缓存实现（推荐，高性能）   |
| `withLinkedHashMap()` | 使用 LinkedHashMap 作为本地缓存实现（轻量级） |
| `limit(int)`          | 本地缓存最大元素数量，默认 100              |

**注意：** `EmbeddedCacheBuilder` 使用 `new` 构造（不是 `newBuilder()`），且没有 `name()` / `keyPrefix()` 方法（这些在
`ExternalCacheBuilder` 上）。

```java
import io.adana.infinite.framework.cache.common.core.builder.EmbeddedCacheBuilder;
import io.adana.infinite.framework.cache.common.core.support.Cache;

@Configuration
public class LocalCacheConfig {

    // Caffeine 本地缓存（推荐）
    @Bean
    public Cache<String, Object> caffeineCache() {
        return new EmbeddedCacheBuilder()
                .withCaffeine()                            // 选择 Caffeine 实现
                .expireAfterWrite(30, TimeUnit.MINUTES)    // 写入后30分钟过期
                .expireAfterAccess(10, TimeUnit.MINUTES)   // 访问后10分钟过期
                .limit(1000)                               // 最大元素数量
                .cacheNullValue(true)                      // 缓存null值
                .buildCache();
    }

    // LinkedHashMap 本地缓存（轻量级，无第三方依赖）
    @Bean
    public Cache<String, Object> linkedHashMapCache() {
        return new EmbeddedCacheBuilder()
                .withLinkedHashMap()                       // 选择 LinkedHashMap 实现
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .limit(500)
                .buildCache();
    }

    // 带监控的本地缓存
    @Bean
    public Cache<String, Object> monitoredLocalCache() {
        return new EmbeddedCacheBuilder()
                .withCaffeine()
                .expireAfterWrite(30, TimeUnit.MINUTES)
                .limit(1000)
                .addMonitor(new DefaultCacheMonitor<>("localCache"))  // 添加监控
                .cachePenetrateProtect(true)                // 启用穿透保护
                .buildCache();
    }
}
```

---

#### 2.2 Jedis 分布式缓存配置 — JedisCacheBuilder

`JedisCacheBuilder` 继承自 `ExternalCacheBuilder`，使用 Jedis 客户端连接 Redis。

**特有方法：**

| 方法                                | 说明                                    |
|-----------------------------------|---------------------------------------|
| `jedisPool(Pool<Jedis>)`          | 设置 Jedis 连接池（单机/Sentinel）             |
| `jedis(UnifiedJedis)`             | 设置 UnifiedJedis 客户端（适用于 JedisCluster） |
| `readFromSlave(boolean)`          | 是否从 Slave 读取，默认 false                 |
| `jedisSlavePools(Pool<Jedis>...)` | 设置 Slave 连接池                          |
| `slaves(UnifiedJedis...)`         | 设置 Slave 客户端                          |
| `slaveReadWeights(int...)`        | Slave 读取权重                            |

```java
import io.adana.infinite.framework.cache.jedis.builder.JedisCacheBuilder;
import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.adana.infinite.framework.cache.common.core.support.java.JavaValueEncoder;
import io.adana.infinite.framework.cache.common.core.support.decoder.DecoderMap;
import redis.clients.jedis.JedisPool;

@Configuration
public class JedisCacheConfig {

    @Bean
    public Pool<Jedis> jedisPool() {
        return new JedisPool("127.0.0.1", 6379);
    }

    // 基本配置
    @Bean
    public Cache<String, Object> jedisCache(Pool<Jedis> jedisPool) {
        return JedisCacheBuilder.newBuilder()
                .jedisPool(jedisPool)                          // Jedis 连接池（必填）
                .keyPrefix("app:")                             // key 前缀
                .expireAfterWrite(1, TimeUnit.HOURS)           // 写入后1小时过期
                .broadcastChannel("cache-broadcast")           // 广播频道
                .valueEncoder(new JavaValueEncoder())          // 值编码器
                .valueDecoder(DecoderMap.defaultJavaValueDecoder())  // 值解码器
                .buildCache();
    }

    // 读写分离配置
    @Bean
    public Cache<String, Object> jedisCacheWithSlave(Pool<Jedis> masterPool, Pool<Jedis> slavePool) {
        return JedisCacheBuilder.newBuilder()
                .jedisPool(masterPool)
                .readFromSlave(true)                           // 启用从Slave读取
                .jedisSlavePools(slavePool)                    // Slave连接池
                .slaveReadWeights(100)                         // Slave读取权重
                .keyPrefix("app:")
                .expireAfterWrite(1, TimeUnit.HOURS)
                .buildCache();
    }

    // 自定义序列化
    @Bean
    public Cache<String, Object> jedisFastjsonCache(Pool<Jedis> jedisPool) {
        return JedisCacheBuilder.newBuilder()
                .jedisPool(jedisPool)
                .keyPrefix("app:")
                .expireAfterWrite(1, TimeUnit.HOURS)
                .valueEncoder(new Fastjson2ValueEncoder())     // Fastjson2 编码
                .valueDecoder(new Fastjson2ValueDecoder())     // Fastjson2 解码
                .cacheNullValue(false)                         // 不缓存null值
                .buildCache();
    }
}
```

---

#### 2.3 Lettuce 分布式缓存配置 — LettuceRedisCacheBuilder

`LettuceRedisCacheBuilder` 继承自 `ExternalCacheBuilder`，使用 Lettuce 客户端连接 Redis，支持异步操作。

**特有方法：**

| 方法                                                      | 说明                                             |
|---------------------------------------------------------|------------------------------------------------|
| `redisClient(AbstractRedisClient)`                      | 设置 Redis 客户端（RedisClient 或 RedisClusterClient） |
| `connection(StatefulConnection<K, V>)`                  | 设置 StatefulConnection 连接                       |
| `pubSubConnection(StatefulRedisPubSubConnection<K, V>)` | 设置 Pub/Sub 连接（广播功能需要）                          |
| `connectionManager(LettuceRedisConnectionManager)`      | 设置连接管理器，默认使用 defaultManager()                  |
| `asyncResultTimeoutInMillis(long)`                      | 异步操作超时时间，默认 1000ms                             |

```java
import io.adana.infinite.framework.cache.lettuce.builder.LettuceRedisCacheBuilder;
import io.adana.infinite.framework.cache.lettuce.manager.LettuceRedisConnectionManager;
import io.adana.infinite.framework.cache.lettuce.codec.LettuceRedisCacheCodec;
import io.adana.infinite.framework.cache.common.core.support.Cache;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.api.StatefulConnection;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;

@Configuration
public class LettuceCacheConfig {

    @Bean
    public RedisClient redisClient() {
        return RedisClient.create(RedisURI.create("127.0.0.1", 6379));
    }

    @Bean
    public StatefulConnection<byte[], byte[]> lettuceConnection(RedisClient redisClient) {
        return redisClient.connect(new LettuceRedisCacheCodec<>());
    }

    @Bean
    public StatefulRedisPubSubConnection<byte[], byte[]> lettucePubSubConnection(RedisClient redisClient) {
        return redisClient.connectPubSub(new LettuceRedisCacheCodec<>());
    }

    // 基本配置
    @Bean
    public Cache<String, Object> lettuceCache(
            RedisClient redisClient,
            StatefulConnection<byte[], byte[]> connection,
            StatefulRedisPubSubConnection<byte[], byte[]> pubSubConnection) {
        return LettuceRedisCacheBuilder.newBuilder()
                .redisClient(redisClient)                              // Redis 客户端（必填）
                .connection(connection)                                // 连接（必填）
                .pubSubConnection(pubSubConnection)                    // Pub/Sub 连接（广播功能需要）
                .connectionManager(LettuceRedisConnectionManager.defaultManager())  // 连接管理器
                .asyncResultTimeoutInMillis(3000)                      // 异步超时时间
                .keyPrefix("app:")
                .expireAfterWrite(1, TimeUnit.HOURS)
                .broadcastChannel("cache-broadcast")                   // 广播频道
                .valueEncoder(new JavaValueEncoder())
                .valueDecoder(DecoderMap.defaultJavaValueDecoder())
                .buildCache();
    }

    // 使用 Fastjson2 序列化
    @Bean
    public Cache<String, Object> lettuceFastjsonCache(
            RedisClient redisClient,
            StatefulConnection<byte[], byte[]> connection) {
        return LettuceRedisCacheBuilder.newBuilder()
                .redisClient(redisClient)
                .connection(connection)
                .keyPrefix("app:")
                .expireAfterWrite(1, TimeUnit.HOURS)
                .valueEncoder(new Fastjson2ValueEncoder())
                .valueDecoder(new Fastjson2ValueDecoder())
                .buildCache();
    }
}
```

---

#### 2.4 Redisson 分布式缓存配置 — RedissonCacheBuilder

`RedissonCacheBuilder` 继承自 `ExternalCacheBuilder`，使用 Redisson 客户端连接 Redis，天然支持分布式锁和广播。

**特有方法：**

| 方法                               | 说明                  |
|----------------------------------|---------------------|
| `redissonClient(RedissonClient)` | 设置 Redisson 客户端（必填） |

```java
import io.adana.infinite.framework.cache.redisson.builder.RedissonCacheBuilder;
import io.adana.infinite.framework.cache.common.core.support.Cache;
import org.redisson.api.RedissonClient;

@Configuration
public class RedissonCacheConfig {

    // 基本配置
    @Bean
    public Cache<String, Object> redissonCache(RedissonClient redissonClient) {
        return RedissonCacheBuilder.newBuilder()
                .redissonClient(redissonClient)                        // Redisson 客户端（必填）
                .keyPrefix("app:")                                     // key 前缀
                .expireAfterWrite(1, TimeUnit.HOURS)                   // 写入后1小时过期
                .broadcastChannel("cache-broadcast")                   // 广播频道
                .valueEncoder(new JavaValueEncoder())                  // 值编码器
                .valueDecoder(DecoderMap.defaultJavaValueDecoder())    // 值解码器
                .buildCache();
    }

    // 带穿透保护
    @Bean
    public Cache<String, Object> redissonCacheWithProtect(RedissonClient redissonClient) {
        return RedissonCacheBuilder.newBuilder()
                .redissonClient(redissonClient)
                .keyPrefix("app:")
                .expireAfterWrite(1, TimeUnit.HOURS)
                .broadcastChannel("cache-broadcast")
                .valueEncoder(new Fastjson2ValueEncoder())
                .valueDecoder(new Fastjson2ValueDecoder())
                .cacheNullValue(true)                                  // 缓存null值
                .cachePenetrateProtect(true)                           // 启用穿透保护
                .buildCache();
    }
}
```

> **注意**：Redisson 模式需要在 Spring 容器中预先配置好 `RedissonClient` Bean，例如：
> ```java
> @Bean(destroyMethod = "shutdown")
> public RedissonClient redissonClient() {
>     Config config = new Config();
>     config.useSingleServer().setAddress("redis://127.0.0.1:6379");
>     return Redisson.create(config);
> }
> ```

---

#### 2.5 Spring Data Redis 分布式缓存配置 — RedisSpringDataCacheBuilder

`RedisSpringDataCacheBuilder` 继承自 `ExternalCacheBuilder`，基于 Spring Data Redis 的 `RedisConnectionFactory`，适合已使用
`spring-boot-starter-data-redis` 的项目。

**特有方法：**

| 方法                                                 | 说明                  |
|----------------------------------------------------|---------------------|
| `connectionFactory(RedisConnectionFactory)`        | 设置 Redis 连接工厂（必填）   |
| `listenerContainer(RedisMessageListenerContainer)` | 设置消息监听容器（广播功能需要，可选） |

```java
import io.adana.infinite.framework.cache.springdata.builder.RedisSpringDataCacheBuilder;
import io.adana.infinite.framework.cache.common.core.support.Cache;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

@Configuration
public class SpringDataCacheConfig {

    // 基本配置
    @Bean
    public Cache<String, Object> springDataRedisCache(RedisConnectionFactory connectionFactory) {
        return RedisSpringDataCacheBuilder.newBuilder()
                .connectionFactory(connectionFactory)                  // Redis 连接工厂（必填）
                .keyPrefix("app:")                                     // key 前缀
                .expireAfterWrite(1, TimeUnit.HOURS)                   // 写入后1小时过期
                .broadcastChannel("cache-broadcast")                   // 广播频道
                .valueEncoder(new JavaValueEncoder())                  // 值编码器
                .valueDecoder(DecoderMap.defaultJavaValueDecoder())    // 值解码器
                .buildCache();
    }

    // 带广播功能的配置
    @Bean
    public Cache<String, Object> springDataRedisCacheWithBroadcast(
            RedisConnectionFactory connectionFactory,
            RedisMessageListenerContainer listenerContainer) {
        return RedisSpringDataCacheBuilder.newBuilder()
                .connectionFactory(connectionFactory)
                .listenerContainer(listenerContainer)                  // 消息监听容器（广播需要）
                .keyPrefix("app:")
                .expireAfterWrite(1, TimeUnit.HOURS)
                .broadcastChannel("cache-broadcast")
                .valueEncoder(new Fastjson2ValueEncoder())
                .valueDecoder(new Fastjson2ValueDecoder())
                .buildCache();
    }
}
```

> **注意**：Spring Data Redis 模式使用 Spring Boot 自动配置的 `RedisConnectionFactory`，无需手动创建。广播功能需要配置
`RedisMessageListenerContainer` Bean：
> ```java
> @Bean
> public RedisMessageListenerContainer redisMessageListenerContainer(RedisConnectionFactory connectionFactory) {
>     RedisMessageListenerContainer container = new RedisMessageListenerContainer();
>     container.setConnectionFactory(connectionFactory);
>     return container;
> }
> ```

---

#### 2.6 多级缓存配置 — MultiLevelCacheBuilder

`MultiLevelCacheBuilder` 用于组合本地缓存和远程缓存，创建多级缓存实例。读取时按顺序从第一级开始查找，写入时所有级别同时写入。

**特有方法：**

| 方法                             | 说明                               |
|--------------------------------|----------------------------------|
| `addCache(Cache... caches)`    | 添加子缓存，参数顺序决定查找优先级（先local后remote） |
| `useExpireOfSubCache(boolean)` | 是否使用子缓存的过期时间，默认 false            |

**限制：**

| 不支持的方法                | 原因                                                              |
|-----------------------|-----------------------------------------------------------------|
| `keyConvertor()`      | MultiLevelCache 不需要独立的 key 转换器，抛出 UnsupportedOperationException |
| `expireAfterAccess()` | MultiLevelCache 不支持访问后过期，抛出 UnsupportedOperationException       |
| `putIfAbsent()`       | MultiLevelCache 不支持条件写入，抛出 UnsupportedOperationException        |

```java
import io.adana.infinite.framework.cache.common.core.builder.EmbeddedCacheBuilder;
import io.adana.infinite.framework.cache.common.core.builder.MultiLevelCacheBuilder;
import io.adana.infinite.framework.cache.jedis.builder.JedisCacheBuilder;
import io.adana.infinite.framework.cache.common.core.support.Cache;
import redis.clients.jedis.JedisPool;

@Configuration
public class MultiLevelCacheConfig {

    @Bean
    public JedisPool jedisPool() {
        return new JedisPool("127.0.0.1", 6379);
    }

    @Bean
    public Cache<String, Object> multiLevelCache(JedisPool jedisPool) {
        // 第1级：本地缓存
        Cache<String, Object> localCache = new EmbeddedCacheBuilder()
                .withCaffeine()
                .expireAfterWrite(10, TimeUnit.MINUTES)    // 本地缓存10分钟
                .limit(1000)                               // 最大1000个元素
                .buildCache();

        // 第2级：远程缓存
        Cache<String, Object> remoteCache = JedisCacheBuilder.newBuilder()
                .jedisPool(jedisPool)
                .keyPrefix("app:")
                .expireAfterWrite(1, TimeUnit.HOURS)       // 远程缓存1小时
                .broadcastChannel("cache-broadcast")       // 广播频道（多节点本地缓存失效）
                .buildCache();

        // 组合为多级缓存
        return MultiLevelCacheBuilder.createMultiLevelCacheBuilder()
                .addCache(localCache, remoteCache)         // 顺序：先查local，再查remote
                .useExpireOfSubCache(true)                 // 使用子缓存各自的过期时间
                .buildCache();
    }
}
```

**`useExpireOfSubCache` 详解：**

- `true`：写入时使用每个子缓存自己的过期时间配置（local 用 local 的，remote 用 remote 的）
- `false`：写入时使用 MultiLevelCache 自身的过期时间配置覆盖所有子缓存

---

#### 2.7 带 CacheLoader 的缓存 — LoadingCache / RefreshCache

通过在 Builder 上设置 `CacheLoader`，可以创建自动加载的缓存实例：

- **LoadingCache**：仅提供自动加载功能，缓存不存在时通过 `CacheLoader` 加载数据
- **RefreshCache**：在 LoadingCache 基础上增加定时刷新功能，通过 `RefreshPolicy` 配置

```java
import io.adana.infinite.framework.cache.common.core.function.CacheLoader;
import io.adana.infinite.framework.cache.common.core.domain.enums.RefreshPolicy;

@Configuration
public class LoadingCacheConfig {

    // LoadingCache：自动加载
    @Bean
    public Cache<String, User> userLoadingCache(JedisPool jedisPool) {
        return JedisCacheBuilder.newBuilder()
                .jedisPool(jedisPool)
                .keyPrefix("user:")
                .expireAfterWrite(30, TimeUnit.MINUTES)
                .cacheNullValue(true)
                .loader((CacheLoader<String, User>) key -> {
                    // 当缓存不存在时，自动通过 loader 加载数据
                    return userRepository.findById(extractId(key));
                })
                .buildCache();
    }

    // RefreshCache：自动加载 + 定时刷新
    @Bean
    public Cache<String, SystemConfig> configRefreshCache(JedisPool jedisPool) {
        return JedisCacheBuilder.newBuilder()
                .jedisPool(jedisPool)
                .keyPrefix("config:")
                .expireAfterWrite(2, TimeUnit.HOURS)           // 缓存2小时过期
                .loader((CacheLoader<String, SystemConfig>) key -> {
                    return configRepository.findLatest();
                })
                .refreshPolicy(RefreshPolicy.newPolicy(30, TimeUnit.MINUTES)   // 每30分钟刷新
                        .expireRefreshAfterLastAccess(2, TimeUnit.HOURS)       // 2小时无访问则停止刷新
                        .refreshLockTimeout(10, TimeUnit.SECONDS))             // 刷新锁超时10秒
                .buildCache();
    }
}
```

> **CacheLoader 接口：**
> ```java
> @FunctionalInterface
> public interface CacheLoader<K, V> extends Function<K, V> {
>     V load(K key) throws Throwable;                   // 加载单个key
>     default Map<? extends K, ? extends V> loadAll(Set<? extends K> keys) throws Throwable;  // 批量加载
>     default boolean banCacheUpdate() { return false; } // 是否禁止更新缓存
> }
> ```

> **RefreshPolicy 配置：**
> ```java
> RefreshPolicy.newPolicy(long refreshTime, TimeUnit timeUnit)  // 创建刷新策略
>     .expireRefreshAfterLastAccess(long time, TimeUnit)        // 最后访问后停止刷新时间
>     .refreshLockTimeout(long time, TimeUnit)                  // 刷新锁超时时间（默认60秒）
> ```

> **重要：** `CacheLoader` 不允许直接设置在 MultiLevelCache 的子缓存上，必须设置在 MultiLevelCacheBuilder 或最终的外层
> Cache 上。

## 高级特性

### 1. 分布式锁

Cache 接口内置分布式锁支持，基于 `putIfAbsent` + Lua 脚本实现，具备以下特性：

- 自动续期调查机制（加锁失败时调查确认实际状态）
- 释放锁时通过 Lua 脚本保证只有锁持有者才能释放
- 支持 try-with-resources 自动释放

```java

@Service
public class InventoryService {

    @Autowired
    private Cache<String, String> cache;

    // try-with-resources 方式（推荐）
    public boolean updateInventory(String productId, int quantity) {
        try (AutoReleaseLock lock = cache.tryLock("lock:inventory:" + productId, 10, TimeUnit.SECONDS)) {
            if (lock != null) {
                // 获取锁成功，执行业务逻辑
                return doUpdateInventory(productId, quantity);
            }
            // 获取锁失败
            return false;
        }  // 自动释放锁
    }

    // tryLockAndRun 简化方式
    public boolean updateInventorySimple(String productId, int quantity) {
        return cache.tryLockAndRun("lock:inventory:" + productId, 10, TimeUnit.SECONDS, () -> {
            doUpdateInventory(productId, quantity);
        });
    }
}
```

**锁配置（在 CacheConfig 中）：**

| 参数                    | 默认值    | 说明                |
|-----------------------|--------|-------------------|
| `tryLockLockCount`    | 2      | 加锁重试次数            |
| `tryLockUnlockCount`  | 2      | 释放锁重试次数           |
| `tryLockInquiryCount` | 1      | 调查次数（加锁失败时确认实际状态） |
| `tryLockBackoffTime`  | 3000ms | 重试退避时间            |

### 2. 缓存监控

框架提供了 `DefaultCacheMonitor` 来收集缓存操作统计信息。

#### 基本使用

```java
import io.adana.infinite.framework.cache.common.core.monitor.DefaultCacheMonitor;

// 创建监控器
DefaultCacheMonitor<String, Object> monitor = new DefaultCacheMonitor<>("userCache");

        // 通过 Builder 添加监控器
        @Bean
        public Cache<String, Object> monitoredCache() {
            return new EmbeddedCacheBuilder()
                    .withCaffeine()
                    .expireAfterWrite(30, TimeUnit.MINUTES)
                    .limit(1000)
                    .addMonitor(monitor)                        // 添加监控器
                    .buildCache();
        }
```

#### CacheStat 统计指标

通过 `monitor.getCacheStat()` 获取统计数据：

| 指标            | 方法                        | 说明                |
|---------------|---------------------------|-------------------|
| **基本信息**      |                           |                   |
| 缓存名称          | `getCacheName()`          | 缓存实例名称            |
| 统计开始时间        | `getStatStartTime()`      | 统计起始时间戳           |
| 统计结束时间        | `getStatEndTime()`        | 统计截止时间戳           |
| **Get 操作**    |                           |                   |
| 命中次数          | `getGetHitCount()`        | 缓存命中次数            |
| 未命中次数         | `getGetMissCount()`       | 缓存未命中次数           |
| 过期次数          | `getGetExpireCount()`     | 缓存已过期次数           |
| 失败次数          | `getGetFailCount()`       | Get 操作失败次数        |
| **Put 操作**    |                           |                   |
| 成功次数          | `getPutSuccessCount()`    | Put 成功次数          |
| 失败次数          | `getPutFailCount()`       | Put 失败次数          |
| **Remove 操作** |                           |                   |
| 成功次数          | `getRemoveSuccessCount()` | Remove 成功次数       |
| 失败次数          | `getRemoveFailCount()`    | Remove 失败次数       |
| **Load 操作**   |                           |                   |
| 成功次数          | `getLoadSuccessCount()`   | 加载成功次数            |
| 失败次数          | `getLoadFailCount()`      | 加载失败次数            |
| **计算指标**      |                           |                   |
| 命中率           | `hitRate()`               | Get 命中率（0.0~1.0）  |
| Get QPS       | `qps()`                   | Get 每秒查询数         |
| Put TPS       | `putTps()`                | Put 每秒事务数         |
| Remove TPS    | `removeTps()`             | Remove 每秒事务数      |
| Load QPS      | `loadQps()`               | Load 每秒查询数        |
| 平均Get时间       | `avgGetTime()`            | Get 操作平均耗时(ms)    |
| 平均Put时间       | `avgPutTime()`            | Put 操作平均耗时(ms)    |
| 平均Remove时间    | `avgRemoveTime()`         | Remove 操作平均耗时(ms) |
| 平均Load时间      | `avgLoadTime()`           | Load 操作平均耗时(ms)   |

#### 自定义监控

实现 `CacheMonitor` 接口可以自定义监控逻辑：

```java

@FunctionalInterface
public interface CacheMonitor<K, V> {
    void afterOperation(CacheEvent<K, V> event);
}

// 自定义监控实现
@Bean
public CacheMonitor<String, Object> customMonitor() {
    return event -> {
        EventType type = event.getEventType();
        long millis = event.getMillis();
        // 自定义处理逻辑，如发送到 Metrics 系统
        metricsService.recordCacheOperation(type.name(), millis);
    };
}
```

### 3. 自定义序列化

框架内置多种序列化策略，可通过 `valueEncoder` 和 `valueDecoder` 配置：

```java
// Java 原生序列化（默认，兼容性最好）
.valueEncoder(new JavaValueEncoder())
        .

valueDecoder(DecoderMap.defaultJavaValueDecoder())

// Fastjson2 序列化（推荐，性能好，可读性强）
        .

valueEncoder(new Fastjson2ValueEncoder())
        .

valueDecoder(new Fastjson2ValueDecoder())

// Kryo5 序列化（高性能）
        .

valueEncoder(new Kryo5ValueEncoder())
        .

valueDecoder(new Kryo5ValueDecoder())

// Kryo4 序列化
        .

valueEncoder(new KryoValueEncoder())
        .

valueDecoder(new KryoValueDecoder())
```

## 完整使用示例

### 用户服务示例

```java

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    // 获取用户信息（缓存30分钟）
    @annotation.Cached(
            name = "user",
            key = "'user:' + #userId",
            expire = 1800,
            condition = "#userId != null"
    )
    public User getUserById(Long userId) {
        return userRepository.findById(userId);
    }

    // 获取用户列表（缓存5分钟）
    @annotation.Cached(
            name = "userList",
            key = "'users:' + #page + ':' + #size",
            expire = 300
    )
    public Page<User> getUserList(int page, int size) {
        return userRepository.findAll(PageRequest.of(page, size));
    }

    // 创建用户（清除用户列表缓存）
    @annotation.CacheInvalidate(name = "userList", key = "'users:' + '*'")
    public User createUser(User user) {
        return userRepository.save(user);
    }

    // 更新用户（更新缓存）
    @annotation.CacheUpdate(
            name = "user",
            key = "'user:' + #user.id",
            value = "#result"
    )
    @annotation.CacheInvalidate(name = "userList", key = "'users:' + '*'")
    public User updateUser(User user) {
        return userRepository.save(user);
    }

    // 删除用户（清除缓存）
    @annotation.CacheInvalidate(name = "user", key = "'user:' + #userId")
    @annotation.CacheInvalidate(name = "userList", key = "'users:' + '*'")
    public void deleteUser(Long userId) {
        userRepository.deleteById(userId);
    }
}
```

### 订单服务示例

```java

@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    // 获取订单详情（缓存30分钟，带穿透保护）
    @annotation.Cached(
            name = "order",
            key = "'order:' + #orderId",
            expire = 1800,
            cacheNullValue = true
    )
    @annotation.CachePenetrationProtect(value = true, timeout = 5)
    public Order getOrder(Long orderId) {
        return orderRepository.findById(orderId);
    }

    // 创建订单（清除用户订单列表缓存）
    @annotation.CacheInvalidate(name = "userOrders", key = "'orders:' + #order.userId")
    public Order createOrder(Order order) {
        return orderRepository.save(order);
    }

    // 更新订单状态（更新订单缓存，清除用户订单列表）
    @annotation.CacheUpdate(
            name = "order",
            key = "'order:' + #orderId",
            value = "#result",
            condition = "#result != null"
    )
    @annotation.CacheInvalidate(name = "userOrders", key = "'orders:' + #userId")
    public Order updateOrderStatus(Long orderId, Long userId, OrderStatus status) {
        Order order = orderRepository.findById(orderId);
        if (order != null) {
            order.setStatus(status);
            return orderRepository.save(order);
        }
        return null;
    }

    // 获取用户订单列表（缓存10分钟，带自动刷新）
    @annotation.Cached(
            name = "userOrders",
            key = "'orders:' + #userId + ':' + #page + ':' + #size",
            expire = 600
    )
    @annotation.CacheRefresh(refresh = 300, expireRefreshAfterLastAccess = 1800)
    public List<Order> getUserOrders(Long userId, int page, int size) {
        return orderRepository.findByUserId(userId, PageRequest.of(page, size));
    }
}
```

### 编程式多级缓存示例

```java

@Service
public class ProductService {

    private final Cache<String, Object> productCache;

    public ProductService(CacheManager<String, Object> cacheManager) {
        this.productCache = cacheManager.getOrCreateCache(
                QuickJavaConfig.newBuilder("product")
                        .cacheType(CacheType.MIXED)
                        .expire(Duration.ofHours(1))
                        .localExpire(Duration.ofMinutes(10))
                        .localLimit(500)
                        .syncLocal(true)
                        .cacheNullValue(true)
                        .build()
        );
    }

    public Product getProduct(Long productId) {
        return (Product) productCache.computeIfAbsent("product:" + productId, key -> {
            return productRepository.findById(productId);
        }, true);
    }

    public void updateProduct(Product product) {
        productRepository.save(product);
        productCache.evict("product:" + product.getId());
    }

    public void updateStock(String productId, int quantity) {
        try (AutoReleaseLock lock = productCache.tryLock("lock:stock:" + productId, 10, TimeUnit.SECONDS)) {
            if (lock != null) {
                // 执行库存更新逻辑
                doUpdateStock(productId, quantity);
            } else {
                throw new RuntimeException("获取库存锁失败");
            }
        }
    }
}
```

## 配置说明

### 缓存类型

| 类型   | 枚举值                | 说明         | 适用场景              |
|------|--------------------|------------|-------------------|
| 本地缓存 | `CacheType.LOCAL`  | 进程内缓存      | 高频访问、数据量小、一致性要求不高 |
| 远程缓存 | `CacheType.REMOTE` | Redis等远程缓存 | 分布式环境、数据一致性要求高    |
| 多级缓存 | `CacheType.MIXED`  | 本地+远程两级缓存  | 性能和一致性要求都较高       |

### 序列化策略

| 策略          | 常量值                      | 说明           | 性能 | 兼容性 |
|-------------|--------------------------|--------------|----|-----|
| `JAVA`      | `SerialPolicy.JAVA`      | Java原生序列化    | 一般 | 最好  |
| `KRYO`      | `SerialPolicy.KRYO`      | Kryo4序列化     | 好  | 一般  |
| `KRYO5`     | `SerialPolicy.KRYO5`     | Kryo5序列化     | 最好 | 一般  |
| `FASTJSON`  | `SerialPolicy.FASTJSON`  | FastJson序列化  | 好  | 好   |
| `FASTJSON2` | `SerialPolicy.FASTJSON2` | FastJson2序列化 | 好  | 好   |

### Key转换器

| 转换器         | 常量值                      | 说明          | 性能 |
|-------------|--------------------------|-------------|----|
| `FASTJSON`  | `KeyConvertor.FASTJSON`  | FastJson转换  | 好  |
| `FASTJSON2` | `KeyConvertor.FASTJSON2` | FastJson2转换 | 好  |
| `JACKSON`   | `KeyConvertor.JACKSON`   | Jackson转换   | 一般 |
| `NONE`      | `KeyConvertor.NONE`      | 不转换，直接使用原对象 | 最好 |

## 最佳实践

### 1. 缓存Key设计

```java
// 推荐：使用有意义的前缀
@annotation.Cached(name = "user", key = "'user:' + #userId")
public User getUserById(Long userId) {
    return userRepository.findById(userId);
}

// 推荐：使用复合Key
@annotation.Cached(name = "order", key = "'order:' + #userId + ':' + #orderId")
public Order getOrder(Long userId, Long orderId) {
    return orderRepository.findByUserIdAndOrderId(userId, orderId);
}
```

### 2. 缓存过期时间设置

```java
// 推荐：根据数据更新频率设置合理的过期时间
@annotation.Cached(name = "config", expire = 3600)  // 配置信息1小时
public SystemConfig getConfig() {
    return configRepository.findLatest();
}

@annotation.Cached(name = "hotData", expire = 300)  // 热点数据5分钟
public List<HotItem> getHotItems() {
    return itemRepository.findHotItems();
}
```

### 3. 缓存穿透防护

```java
// 推荐：对可能不存在的数据添加穿透防护
@annotation.Cached(name = "user", expire = 300, cacheNullValue = true)
@annotation.CachePenetrationProtect(value = true, timeout = 5)
public User getUserById(Long userId) {
    return userRepository.findById(userId);
}
```

### 4. 缓存雪崩防护

```java
// 推荐：为不同的缓存设置不同的过期时间
@annotation.Cached(name = "user", expire = 1800)
public User getUserById(Long userId) {
    return userRepository.findById(userId);
}

@annotation.Cached(name = "product", expire = 2100)  // 不同的过期时间
public Product getProductById(Long productId) {
    return productRepository.findById(productId);
}
```

### 5. 多级缓存一致性

```java
// 推荐：MIXED模式下启用 syncLocal，确保缓存更新后所有节点的本地缓存失效
@annotation.Cached(
        name = "product",
        cacheType = CacheType.MIXED,
        expire = 3600,
        localExpire = 600,
        syncLocal = true          // 广播通知其他节点使本地缓存失效
)
public Product getProductById(Long productId) {
    return productRepository.findById(productId);
}
```

### 6. Builder 选择指南

| 场景                         | 推荐Builder                             | 原因        |
|----------------------------|---------------------------------------|-----------|
| 纯本地缓存                      | `EmbeddedCacheBuilder.withCaffeine()` | 高性能，无网络开销 |
| 纯远程缓存（简单场景）                | `JedisCacheBuilder`                   | 简单易用      |
| 纯远程缓存（异步需求）                | `LettuceRedisCacheBuilder`            | 支持异步操作    |
| 纯远程缓存（分布式锁强需求）             | `RedissonCacheBuilder`                | 原生支持分布式锁  |
| 纯远程缓存（已有Spring Data Redis） | `RedisSpringDataCacheBuilder`         | 复用已有连接    |
| 多级缓存                       | `MultiLevelCacheBuilder`              | 兼顾性能与一致性  |

## 故障排查

### 1. 缓存不生效

- 检查是否添加了 `@annotation.EnableMethodCache` 注解
- 检查 `basePackages` 是否包含了服务类所在包
- 检查缓存配置是否正确
- 检查方法是否为 public（Spring AOP 限制）
- 检查 condition 条件是否满足
- 检查 `enabled` 是否为 false（如是，需配合 `@annotation.EnableCache`）
- 检查是否同类内部调用（Spring AOP 不代理内部调用）

### 2. 缓存更新失败

- 检查 key 表达式是否正确
- 检查 value 表达式是否正确
- 检查 condition 条件是否满足
- 检查序列化配置是否正确（编码/解码器需匹配）
- 检查 `@annotation.CacheUpdate` 的 `name` 是否与 `@annotation.Cached` 的 `name` 一致

### 3. 缓存性能问题

- 检查缓存过期时间设置是否合理
- 检查是否使用了合适的缓存类型（高频数据考虑 MIXED）
- 检查序列化策略是否高效（FASTJSON2 优于 JAVA）
- 检查网络连接是否正常
- 通过 `DefaultCacheMonitor` 查看命中率等统计指标

### 4. 多级缓存不一致

- 检查是否配置了 `broadcastChannel`
- 检查是否启用了 `syncLocal = true`
- 检查远程缓存客户端是否支持 Pub/Sub（Jedis/Lettuce/Redisson/SpringData 均支持）

## 版本历史

### v1.0.0 (2025-06-04)

- 初始版本发布
- 支持本地缓存（Caffeine、LinkedHashMap）
- 支持分布式缓存（Jedis、Lettuce、Spring Data Redis、Redisson）
- 支持多级缓存
-

支持缓存注解（@annotation.Cached、@annotation.CacheUpdate、@annotation.CacheInvalidate、@annotation.CacheRefresh、@annotation.CachePenetrationProtect）

- 支持分布式锁（tryLock / tryLockAndRun）
- 支持缓存监控（DefaultCacheMonitor）
- 支持 LoadingCache / RefreshCache 自动加载和刷新

## 贡献指南

欢迎贡献代码！请遵循以下步骤：

1. Fork 本仓库
2. 创建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 开启 Pull Request

## 许可证

本项目采用 Apache License 2.0 许可证。详情请参阅 [LICENSE](LICENSE) 文件。

## 联系方式

-

项目主页：[https://github.com/stanley760/infinite-spring-boot-starter-cache](https://github.com/stanley760/infinite-spring-boot-starter-cache)
-
问题反馈：[https://github.com/stanley760/infinite-spring-boot-starter-cache/issues](https://github.com/stanley760/infinite-spring-boot-starter-cache/issues)

- 邮箱：merin@outlook.com

## 致谢

感谢所有为本项目做出贡献的开发者！
