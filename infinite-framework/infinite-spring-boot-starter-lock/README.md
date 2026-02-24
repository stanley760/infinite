# Distributed Lock (infinite-spring-boot-starter-lock)

## 概述

`infinite-spring-boot-starter-lock` 是一个功能强大且易于使用的分布式锁组件，支持多种锁实现（Redis、Redisson、ZooKeeper、Etcd），提供注解和编程式两种使用方式。

## 功能特性

- ✅ 支持多种锁实现：Redis、Redisson、ZooKeeper、Etcd
- ✅ 注解方式使用（@DistributedLock）
- ✅ 编程式使用（DistributedLockFactory）
- ✅ 支持 SpEL 表达式进行锁名称动态装配
- ✅ 自动释放锁
- ✅ 可配置的过期时间和获取超时时间
- ✅ 支持重试机制
- ✅ 简单的配置方式（支持属性转换器）

## 快速开始

### 1. 引入依赖

根据需要选择对应的依赖：

```xml
<!-- 基础依赖（必选） -->
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-lock</artifactId>
    <version>${infinite.version}</version>
</dependency>

<!-- 使用 ZooKeeper 锁（可选） -->
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-zookeeper</artifactId>
    <version>${infinite.version}</version>
</dependency>

<!-- 使用 Etcd 锁（可选） -->
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-etcd</artifactId>
    <version>${infinite.version}</version>
</dependency>

<!-- 使用 Redis 锁（可选，需要额外依赖【默认使用了lettuce,如需要jedis需要额外引入并排除lettuce】） -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>

<!-- 使用 Redisson 锁（可选，需要额外依赖） -->
<dependency>
    <groupId>org.redisson</groupId>
    <artifactId>redisson-spring-boot-starter</artifactId>
    <version>${redisson.version}</version>
</dependency>
```

### 2. 配置

在 `application.yml` 或 `application.properties` 中配置分布式锁：

```yaml
infinite:
  distributed:
    lock:
      name: my-app-lock-prefix   # 锁前缀，用于区分不同应用
      expire: 30000              # 默认锁过期时间（ms），默认：30000
      acquireLockTimeout: 3000   # 获取锁超时时间（ms），默认：3000
      retryTimes: 5              # 重试次数，默认：5
      retryIntervalTimeout: 200  # 重试间隔（ms），默认：200
      # 锁服务实现，支持两种配置方式：
      # 1. 简单名称方式（推荐）
      lockService: redis
      # 2. 类路径方式（保持兼容）
      # lockService: io.adana.infinite.framework.lock.service.RedisLockServiceImpl

  # ZooKeeper 配置（仅当使用 ZooKeeper 锁时需要）
  zookeeper:
    nodes: 127.0.0.1:2181,192.168.1.100:2181

  # Etcd 配置（仅当使用 Etcd 锁时需要）
  etcd:
    enable: true
    endpoints: http://localhost:2379,http://localhost:2380
    connect-timeout: 5000
    request-timeout: 5000
    idle-timeout: 30000
    ssl-enabled: false
    lease-ttl: 30
    retry:
      enabled: true
      max-attempts: 3
      initial-backoff-ms: 100
      max-backoff-ms: 5000

# Redis 配置（仅当使用 Redis/Redisson 锁时需要）
# 单节点模式（默认）
spring:
  redis:
    host: 127.0.0.1
    port: 6379
    database: 0
    timeout: 6000
    jedis:
      pool:
        max-active: 200
        max-wait: -1
        max-idle: 10
        min-idle: 0
```

### 3. Redis 高可用配置

#### 3.1 哨兵模式配置

当使用 Redis 哨兵模式时，配置如下：

```yaml
# Redis 哨兵模式配置
spring:
  redis:
    database: 0
    timeout: 6000ms
    password: your-redis-password
    sentinel:
      master: mymaster                 # 哨兵监控的主节点名称
      nodes: 127.0.0.1:26379,127.0.0.1:26380,127.0.0.1:26381
    jedis:
      pool:
        max-active: 200
        max-wait: -1ms
        max-idle: 10
        min-idle: 0
```

#### 3.2 主从模式配置

当使用 Redis 主从模式时，配置如下：

```yaml
# Redis 主从模式配置
spring:
  redis:
    database: 0
    timeout: 6000ms
    password: your-redis-password
    host: 127.0.0.1          # 主节点地址
    port: 6379               # 主节点端口
    lettuce:
      pool:
        max-active: 200
        max-wait: -1ms
        max-idle: 10
        min-idle: 0
      shutdown-timeout: 100ms
```

#### 3.3 集群模式配置

当使用 Redis 集群模式时，配置如下：

```yaml
# Redis 集群模式配置
spring:
  redis:
    database: 0
    timeout: 6000ms
    password: your-redis-password
    cluster:
      nodes: 127.0.0.1:7000,127.0.0.1:7001,127.0.0.1:7002,127.0.0.1:7003,127.0.0.1:7004,127.0.0.1:7005
      max-redirects: 3
    lettuce:
      pool:
        max-active: 200
        max-wait: -1ms
        max-idle: 10
        min-idle: 0
      shutdown-timeout: 100ms
```

#### 3.4 Redisson 额外配置

如果使用 Redisson 锁服务，还可以添加 Redisson 特定的配置：

```yaml
# Redisson 额外配置（可选）
redisson:
  thread-pool-size: 16
  netty-thread-pool-size: 32
  codec: org.redisson.codec.JsonJacksonCodec
  transport-mode: NIO
  # Redisson 哨兵模式配置（可选，如使用 spring.redis.sentinel 配置则可省略）
  # sentinelServersConfig:
  #   masterName: mymaster
  #   sentinelAddresses:
  #     - "redis://127.0.0.1:26379"
  #     - "redis://127.0.0.1:26380"
  #     - "redis://127.0.0.1:26381"
  #   password: your-redis-password
  #   database: 0


## 使用方式

### 方式一：注解方式（推荐）

```java
import io.adana.infinite.framework.lock.annotation.DistributedLock;
import org.springframework.stereotype.Service;

@Service
public class OrderService {

    /**
     * 使用分布式锁保护的方法
     *
     * @param orderId 订单ID
     * @param amount 订单金额
     */
    @DistributedLock(
        value = "createOrder",
        names = {"#orderId"},
        expire = 5000,
        acquireLockTimeout = 2000,
        lockReleaseAutomatically = true
    )
    public void createOrder(String orderId, Double amount) {
        // 业务逻辑
        System.out.println("正在处理订单: " + orderId);
        // 模拟长时间操作
        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("订单处理完成: " + orderId);
    }
}
```

### 方式二：编程式使用

```java
import io.adana.infinite.framework.lock.domain.po.DistributedLockInfo;
import io.adana.infinite.framework.lock.factory.DistributedLockFactory;
import org.springframework.stereotype.Service;

@Service
public class ProductService {

    private final DistributedLockFactory distributedLockFactory;

    public ProductService(DistributedLockFactory distributedLockFactory) {
        this.distributedLockFactory = distributedLockFactory;
    }

    public void updateProductInventory(String productId, int quantity) {
        String lockName = "updateProduct_" + productId;
        DistributedLockInfo lockInfo = null;

        try {
            // 尝试获取锁
            lockInfo = distributedLockFactory.acquire(
                lockName,
                "unique-value",
                5000,    // 过期时间
                2000,    // 获取超时时间
                null     // 使用默认锁服务
            );

            if (lockInfo != null) {
                // 执行业务逻辑
                System.out.println("更新商品库存: " + productId);
            } else {
                System.out.println("获取锁失败");
            }
        } finally {
            // 释放锁
            if (lockInfo != null) {
                distributedLockFactory.release(lockInfo);
            }
        }
    }
}
```

## API 参考

### 1. @DistributedLock 注解属性

| 属性名                | 类型                  | 描述                                                                 | 默认值                          |
|-----------------------|-----------------------|----------------------------------------------------------------------|---------------------------------|
| `value`               | `String`              | 锁的基础名称                                                         | 空字符串                        |
| `names`               | `String[]`            | 使用 SpEL 表达式指定的动态锁名称参数，用于拼接完整锁名称              | 空数组                          |
| `expire`              | `long`                | 锁过期时间（毫秒）                                                   | `-1`（使用配置文件中的默认值）  |
| `acquireLockTimeout`  | `long`                | 获取锁超时时间（毫秒）                                               | `-1`（使用配置文件中的默认值）  |
| `lockReleaseAutomatically` | `boolean`        | 是否自动释放锁                                                     | `true`                          |
| `lockService`         | `Class<?>`            | 锁服务实现类                                                         | `DistributedLockService.class`  |

### 2. 配置属性

| 属性路径                       | 类型       | 描述                                                                 | 默认值          |
|--------------------------------|------------|----------------------------------------------------------------------|-----------------|
| `infinite.distributed.lock.name` | `String` | 锁前缀                                                               | -               |
| `infinite.distributed.lock.expire` | `Long` | 默认锁过期时间（毫秒）                                               | 30000           |
| `infinite.distributed.lock.acquireLockTimeout` | `Long` | 默认获取锁超时时间（毫秒）                                         | 3000            |
| `infinite.distributed.lock.retryTimes` | `Integer` | 获取锁失败重试次数                                                   | 5               |
| `infinite.distributed.lock.retryIntervalTimeout` | `Long` | 重试间隔（毫秒）                                                     | 200             |
| `infinite.distributed.lock.lockService` | `Class<?>`| 锁服务实现类，支持简单名称（如 "redis"）或完整类路径                 | -               |

### 3. DistributedLockFactory 接口

```java
// 获取锁
DistributedLockInfo<?> acquire(String key, String value, long expireTime,
                               long acquireLockTimeout, Class<? extends DistributedLockService<?>> serviceParams)

// 释放锁
<T> Boolean release(DistributedLockInfo<T> lock)
```

## 支持的锁实现

| 锁类型    | 简单名称   | 实现类                                  | 依赖需求                  |
|-----------|------------|---------------------------------------|---------------------------|
| Redis     | redis      | RedisLockServiceImpl                  | 内置支持                  |
| Redisson  | redisson   | RedissonLockServiceImpl               | 内置支持                  |
| ZooKeeper | zookeeper  | ZookeeperLockServiceImpl              | 需要 infinite-spring-boot-starter-zookeeper |
| Etcd      | etcd       | EtcdLockServiceImpl                   | 需要 infinite-spring-boot-starter-etcd |

## 高级特性

### 1. SpEL 表达式支持

`@DistributedLock` 注解的 `names` 属性支持 SpEL 表达式，允许根据方法参数动态生成锁名称：

```java
@DistributedLock(
    value = "updateUser",
    names = {"#user.id", "#user.role"}
)
public void updateUser(User user) {
    // 业务逻辑
}
```

### 2. 自定义锁服务

如果需要实现自定义锁服务，可以实现 `DistributedLockService` 接口：

```java
import io.adana.infinite.framework.lock.service.DistributedLockService;

public class CustomLockServiceImpl implements DistributedLockService<Object> {

    @Override
    public Object acquire(String key, String value, long expireTime, long acquireLockTimeout) throws Exception {
        // 实现获取锁逻辑
        return null;
    }

    @Override
    public Boolean release(String key, String value, Object instance) {
        // 实现释放锁逻辑
        return null;
    }
}
```

## 常见问题

### 1. 锁无法释放

确保 `lockReleaseAutomatically` 属性设置为 `true`（默认值），或者在编程式使用时在 `finally` 块中调用 `release` 方法。

### 2. 获取锁超时

- 调整 `acquireLockTimeout` 属性，增加获取锁的等待时间
- 调整 `retryTimes` 和 `retryIntervalTimeout` 属性，增加重试次数和间隔

### 3. 锁过期时间设置

确保 `expire` 属性值大于业务执行时间，防止锁被提前释放导致数据不一致。

## 故障排除

### 1. 查看日志

启用调试日志可以帮助定位问题：

```yaml
logging:
  level:
    io.adana.infinite.framework.lock: DEBUG
```

### 2. 常见异常

- `DistributedLockException.PROPERITIES_NOT_BE_NULL` - 配置属性未正确加载
- `DistributedLockException.LOCK_IMPLEMENTATION_NOT_BE_EMPTY` - 锁服务实现类未找到
- `DistributedLockException.ACQUIRE_LOCK_FAILURE` - 获取锁失败
- `DistributedLockException.RELEASE_LOCK_FAILURE` - 释放锁失败

## 相关项目

- [infinite-spring-boot-starter-zookeeper](https://github.com/adana-io/infinite/tree/main/infinite-framework/infinite-spring-boot-starter-zookeeper)
- [infinite-spring-boot-starter-etcd](https://github.com/adana-io/infinite/tree/main/infinite-framework/infinite-spring-boot-starter-etcd)

## License

[Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)
