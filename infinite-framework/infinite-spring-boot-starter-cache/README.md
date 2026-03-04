## 分布式缓存

- [x] ~~提供统一的API访问Cache，并可通过注解创建并配置Cache实例~~
- [x] ~~通过注解实现声明式的方法缓存，支持TTL和两级缓存~~
- [x] ~~增加了对 jedis 客户端的支持~~
- [x] ~~增加了对 Lettuce 客户端的支持~~
- [ ] 增加了对 Redisson 客户端的支持
- [x] ~~分布式多级缓存场景，缓存更新后，自动让所有的local cache失效~~
- [x] ~~支持异步Cache API~~
- [x] ~~缓存指标监控~~
- [x] 增加对不同类型缓存对应的锁实现，保证缓存的每个操作都是线程安全的
- [x] 集成Hazelcast 缓存实例页面管理, 提供缓存实例的增删改查，业务缓存管理权限控制

## Schedule

- [ ] ~~需要剥离jedis和lettuce的依赖~~(lettuce直接使用spring-data-redis)
- [x] ~~抽象Cache基本的操作,公共配置代码，差异化在单独实现(避免jetcache的多层继承结构，导致代码耦合过高)~~
- [ ] 公用caffeine、jedis、lettuce、redisson等config,尽可能抽象出相同的配置代码逻辑。
- [ ] 添加对@Cacheable、@CachePut、@CacheEvict等注解的支持
- [ ] 添加英文文档

## 如何设计一个优秀的缓存组件？

### 1.明确需求

- 支持本地缓存和分布式缓存
- 提供使用简单易于上手的API,减少学习成本(yaml配置、注解配置、javaConfig配置)
- 支持多种缓存客户端(如Ehcache、Redis、Caffeine等)
- 支持TTL(Time To Live)策略
- 支持缓存失效策略
- 支持多级缓存
- 支持缓存统计指标
- 支持异步缓存操作

### 2.架构设计

1. 提供基本Cache抽象API，方便切换不同的缓存实现
2. 通过多种注解即可实现缓存逻辑，使开发者只需关注业务逻辑
3. 多线程并发操作（更新、删除）同一缓存，利用分布式锁全局只刷新一台机器
4. 自动刷新策略，避免缓存击穿问题

## yml配置

1. 通用yaml配置

```yaml
infinite:
  cache:
    local:
      default: # ${groupName} 默认组(缓存实例分组名，将自动作为key的前缀)
        type: caffeine
        limit: 100
        keyConvertor: fastjson    # key转换器，支持fastjson、jackson
        expireAfterWrite: 1000  # 失效时间，单位：毫秒 
        expireAfterAccess: 5000 # 未范围失效时间，单位：毫秒 默认为: -1 表示永不过期

      user: # 用户组
        type: linkedHashMap
        limit: 500
        keyConvert: fastjson
        expireAfterWrite: 1000
        expireAfterAccess: 5000

    remote:
      default: # 默认分布式缓存组
        type: redis
        keyPrefix: defaultKeyPrefix
        keyConvertor: fastjson
        valueEncode: java
        valueDecode: java
        expireAfterWrite: 1000
        expireAfterAccess: 5000
        timeout: 2000
        connectionTimeout: 2000
        broadcastChannel: projectA
        host: ${redis.host}
        port: ${redis.port}
        user: root
        password: 123456
        poolConfig:
          minIdle: 5
          maxIdle: 20
          maxTotal: 50
    monitor:
      statIntervalMinutes: 10 # 统计间隔，单位：分钟
```

2. lettuce配置(redis集群)

```yaml
infinite:
  cache:
    local:

    remote:
      default:
        type: lettuce
        keyPrefix: defaultKeyPrefix
        keyConvertor: fastjson
        broadcastChannel: infinite-admin
        expireAfterWrite: 1000
        expireAfterAccess: 5000
        poolConfig:
          minIdle: 5
          maxIdle: 20
          maxTotal: 50
        mode: cluster
        uri:
          - redis://127.0.0.1:7000
          - redis://127.0.0.1:7001
          - redis://127.0.0.1:7002
```

3. redisson配置

```yaml
infinite:
  cache:
    remote:
      default:
        type: redisson
        expireAfterWrite: 1000
        expireAfterAccess: 5000
        keyPrefix: defaultKeyPrefix
        keyConvertor: fastjson
        broadcastChannel: infinite-admin
```

## JavaConfig 配置

### 1. 本地缓存配置

#### 1.1 使用 Caffeine 本地缓存

```java
import io.adana.infinite.framework.cache.common.core.builder.EmbeddedCacheBuilder;
import io.adana.infinite.framework.cache.common.core.support.Cache;

@Bean
public Cache<String, Object> caffeineCache() {
    return EmbeddedCacheBuilder.newBuilder()
            .withCaffeine()
            .name("userCache")
            .expireAfterWrite(30, TimeUnit.MINUTES)
            .expireAfterAccess(10, TimeUnit.MINUTES)
            .limit(1000)
            .buildCache();
}
```

#### 1.2 使用 LinkedHashMap 本地缓存

```java
import io.adana.infinite.framework.cache.common.core.builder.EmbeddedCacheBuilder;
import io.adana.infinite.framework.cache.common.core.support.Cache;

@Bean
public Cache<String, Object> linkedHashMapCache() {
    return EmbeddedCacheBuilder.newBuilder()
            .withLinkedHashMap()
            .name("tempCache")
            .expireAfterWrite(10, TimeUnit.MINUTES)
            .limit(500)
            .buildCache();
}
```

### 2. 分布式缓存配置

#### 2.1 使用 Jedis 客户端

##### 单机模式

```java
import io.adana.infinite.framework.cache.jedis.builder.JedisCacheBuilder;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

@Bean
public Cache<String, Object> jedisCache() {
    JedisPoolConfig poolConfig = new JedisPoolConfig();
    poolConfig.setMaxTotal(50);
    poolConfig.setMaxIdle(20);
    poolConfig.setMinIdle(5);

    JedisPool jedisPool = new JedisPool(poolConfig, "localhost", 6379);

    return JedisCacheBuilder.newBuilder()
            .name("remoteCache")
            .jedisPool(jedisPool)
            .keyPrefix("app:")
            .expireAfterWrite(1, TimeUnit.HOURS)
            .broadcastChannel("cache-broadcast")
            .buildCache();
}
```

##### 主从模式

```java
@Bean
public Cache<String, Object> jedisMasterSlaveCache() {
    JedisPool masterPool = new JedisPool("localhost", 6379);
    JedisPool slavePool1 = new JedisPool("localhost", 6380);
    JedisPool slavePool2 = new JedisPool("localhost", 6381);

    return JedisCacheBuilder.newBuilder()
            .name("masterSlaveCache")
            .jedisPool(masterPool)
            .jedisSlavePools(slavePool1, slavePool2)
            .slaveReadWeights(1, 1) // 权重配置
            .readFromSlave(true)
            .keyPrefix("app:")
            .expireAfterWrite(1, TimeUnit.HOURS)
            .buildCache();
}
```

#### 2.2 使用 Lettuce 客户端

```java
import io.adana.infinite.framework.cache.lettuce.builder.LettuceRedisCacheBuilder;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;

@Bean
public Cache<String, Object> lettuceCache() {
    RedisClient redisClient = RedisClient.create("redis://localhost:6379");
    StatefulRedisConnection<String, Object> connection = redisClient.connect();

    return LettuceRedisCacheBuilder.newBuilder()
            .name("lettuceCache")
            .redisClient(redisClient)
            .connection(connection)
            .keyPrefix("app:")
            .expireAfterWrite(1, TimeUnit.HOURS)
            .broadcastChannel("cache-broadcast")
            .asyncResultTimeoutInMillis(5000)
            .buildCache();
}
```

##### Lettuce 集群模式

```java
import io.lettuce.core.cluster.RedisClusterClient;

@Bean
public Cache<String, Object> lettuceClusterCache() {
    RedisClusterClient clusterClient = RedisClusterClient.create(
            "redis://localhost:7000",
            "redis://localhost:7001",
            "redis://localhost:7002"
    );

    return LettuceRedisCacheBuilder.newBuilder()
            .name("lettuceClusterCache")
            .redisClient(clusterClient)
            .keyPrefix("cluster:")
            .expireAfterWrite(2, TimeUnit.HOURS)
            .broadcastChannel("cluster-broadcast")
            .buildCache();
}
```

#### 2.3 使用 Redisson 客户端

```java
import io.adana.infinite.framework.cache.redisson.builder.RedissonCacheBuilder;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;

@Bean
public Cache<String, Object> redissonCache() {
    Config config = new Config();
    config.useSingleServer()
          .setAddress("redis://localhost:6379")
          .setPassword("your-password");

    RedissonClient redissonClient = Redisson.create(config);

    return RedissonCacheBuilder.newBuilder()
            .name("redissonCache")
            .redissonClient(redissonClient)
            .keyPrefix("app:")
            .expireAfterWrite(1, TimeUnit.HOURS)
            .broadcastChannel("cache-broadcast")
            .buildCache();
}
```

### 3. 多级缓存配置

两级缓存（本地 + 远程）可以显著提升性能，同时保证数据一致性。

```java
import io.adana.infinite.framework.cache.common.core.builder.MultiLevelCacheBuilder;

@Bean
public Cache<String, Object> multiLevelCache() {
    // 本地缓存
    Cache<String, Object> localCache = EmbeddedCacheBuilder.newBuilder()
            .withCaffeine()
            .name("local")
            .expireAfterWrite(10, TimeUnit.MINUTES)
            .limit(1000)
            .buildCache();

    // 远程缓存
    Cache<String, Object> remoteCache = JedisCacheBuilder.newBuilder()
            .name("remote")
            .jedisPool(jedisPool())
            .keyPrefix("app:")
            .expireAfterWrite(1, TimeUnit.HOURS)
            .broadcastChannel("multi-level-broadcast")
            .buildCache();

    // 多级缓存
    return MultiLevelCacheBuilder.createMultiLevelCacheBuilder()
            .name("multiLevelCache")
            .addCache(localCache, remoteCache)
            .useExpireOfSubCache(true)
            .buildCache();
}
```

### 4. 缓存监控配置

```java
import io.adana.infinite.framework.cache.common.core.monitor.DefaultCacheMonitor;
import io.adana.infinite.framework.cache.common.core.function.CacheMonitor;

@Bean
public CacheMonitor<String, Object> cacheMonitor() {
    return new DefaultCacheMonitor<>("userCache");
}

@Bean
public Cache<String, Object> monitoredCache() {
    return EmbeddedCacheBuilder.newBuilder()
            .withCaffeine()
            .name("userCache")
            .expireAfterWrite(30, TimeUnit.MINUTES)
            .limit(1000)
            .addMonitor(cacheMonitor())
())  // 添加监控器
            .buildCache();
}
```

### 5. 高级配置选项

#### 5.1 自定义序列化

```java
// 使用 FastJSON 序列化
@Bean
public Cache<String, Object> fastjsonCache() {
    return JedisCacheBuilder.newBuilder()
            .name("fastjsonCache")
            .jedisPool(jedisPool())
            .valueEncoder(new Fastjson2ValueEncoder())
            .valueDecoder(new Fastjson2ValueDecoder())
            .buildCache();
}

// 使用 Kryo5 序列化
@Bean
public Cache<String, Object> kryo5Cache() {
    return JedisCacheBuilder.newBuilder()
            .name("kryo5Cache")
            .jedisPool(jedisPool())
            .valueEncoder(new Kryo5ValueEncoder())
            .valueDecoder(new Kryo5ValueDecoder())
            .buildCache();
}
```

#### 5.2 自定义 Key 转换器

```java
@Bean
public Cache<String, Object> customKeyCache() {
    return JedisCacheBuilder.newBuilder()
            .name("customKeyCache")
            .jedisPool(jedisPool())
            .keyConvertor(obj -> "CUSTOM:" + obj.hashCode())
            .buildCache();
}
```

#### 5.3 缓存穿透保护

```java
@Bean
public Cache<String, Object> protectedCache() {
    return JedisCacheBuilder.newBuilder()
            .name("protectedCache")
            .jedisPool(jedisPool())
            .cachePenetrateProtect(true)
            .cacheNullValue(false)  // 不缓存 null 值
            .buildCache();
}
```

## 注解使用指北

### 1. 启用方法缓存

在 Spring Boot 应用启动类上添加 `@EnableMethodCache` 注解：

```java
import io.adana.infinite.framework.cache.common.config.annotation.EnableMethodCache;

@SpringBootApplication
@EnableMethodCache(basePackages = "com.example.service")
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
```

### 2. @Cached - 缓存查询结果

在方法上使用 `@Cached` 注解，自动缓存方法的返回值。

#### 2.1 基础用法

```java
import io.adana.infinite.framework.cache.common.config.annotation.Cached;

@Service
public class UserService {

    @Cached(name = "user", expire = 30)
    public User getUserById(Long userId) {
        return userRepository.findById(userId);
    }
}
```

#### 2.2 参数说明

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| `name` | String | `"default"` | 缓存实例名称，用于显示统计信息和作为 key 前缀 |
| `group` | String | `"default"` | 缓存组名称，对应配置中的分组 |
| `cacheType` | CacheType | `REMOTE` | 缓存类型：`LOCAL`、`REMOTE`、`MIXED` |
| `expire` | int | `-1` | 缓存过期时间，单位由 timeUnit 指定 |
| `timeUnit` | TimeUnit | `SECONDS` | 过期时间单位 |
| `localExpire` | int -1` | 本地缓存过期时间（cacheType=both 时使用） |
| `localLimit` | int | `-1` | 本地缓存最大元素数量 |
| `syncLocal` | boolean | `false` | 是否同步本地缓存（多级缓存时） |
| `serialPolicy` | String | `"JAVA"` | 序列化策略：`JAVA`、`KRYO`、`KRYO5`、`FASTJSON2` |
| `keyConvertor` | String | - | key 转换器：`fastjson`、`jackson` |
| `key` | String | - | 自定义 key 表达式 |
| `cacheNullValue` | boolean | `false` | 是否缓存 null 值 |
| `enabled` | boolean | `true` | 是否启用缓存 |
| `condition` | String | - | 缓存条件表达式 |
| `postCondition` | String | - | 缓存更新条件表达式 |

#### 2.3 使用示例

##### 自定义缓存 Key

```java
@Cached(name = "user", key = "'user:' + #userId")
public User getUserById(Long userId) {
    return userRepository.findById(userId);
}

@Cached(name = "order", key = "'order:' + #userId + ':' + #orderId")
public Order getOrder(Long userId, Long orderId) {
    return orderRepository.findByUserIdAndOrderId(userId, orderId);
}
```

##### 使用本地缓存

```java
@Cached(
    name = "hotData",
    cacheType = CacheType.LOCAL,
    expire = 10,
    timeUnit = TimeUnit.MINUTES,
    localLimit = 1000
)
public List<HotItem> getHotItems() {
    return itemRepository.findHotItems();
}
```

##### 使用多级缓存

```java
@Cached(
    name = "product",
    cacheType = CacheType.MIXED,
    expire = 3600,          // 远程缓存 1 小时
    localExpire = 600,      // 本地缓存 10 分钟
    syncLocal = true,       // 同步本地缓存
    serialPolicy = "KRYO5"  // 使用 Kryo5 序列化
)
public Product getProductById(Long productId) {
    return productRepository.findById(productId);
}
```

##### 条件缓存

```java
@Cached(
    name = "userProfile",
    condition = "#userId != null",
    postCondition = "#result != null"
)
public UserProfile getUserProfile(Long userId) {
    return userProfileRepository.findByUserId(userId);
}
```

### 3. @CacheUpdate - 更新缓存

当方法执行成功后，将返回值更新到缓存中。

```java
@CacheUpdate(
    name = "user",
    key = "'user:' + #user.id",
    value = "#user"
)
public User updateUser(User user) {
    return userRepository.save(user);
}

@CacheUpdate(
    name = "user",
    key = "'user:' + #userId",
    value = "#result",
    multi = false
)
public User updateUserName(Long userId, String name) {
    User user = userRepository.findById(userId);
    user.setName(name);
    return userRepository.save(user);
}
```

#### 参数说明

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| `name` | String | - | 要更新的缓存实例名称（必填） |
| `group` | String | `"default"` | 缓存组名称 |
| `key` | String | - | 缓存 key 表达式 |
| `value` | String | - | 缓存值表达式（必填） |
| `condition` | String | - | 更新条件表达式 |
| `multi` | boolean | `false` | 是否批量更新 |

### 4. @CacheInvalidate - 使缓存失效

当方法执行成功后，使指定的缓存失效。

```java
@CacheInvalidate(name = "user", key = "'user:' + #userId")
public void deleteUser(Long userId) {
    userRepository.deleteById(userId);
}

// 批量失效
@CacheInvalidate(name = "user", key = "'user:' + #userId", multi = true)
public void deleteUsers(List<Long> userIds) {
    userRepository.deleteAllById(userIds);
}

// 同时失效多个缓存
@CacheInvalidate(name = "user", key = "'user:' + #userId")
@CacheInvalidate(name = "userProfile", key = "'profile:' + #userId")
public void deleteUserAndProfile(Long userId) {
    userRepository.deleteById(userId);
    userProfileRepository.deleteById(userId);
}

// 条件失效
@CacheInvalidate(
    name = "user",
    key = "'user:' + #userId",
    condition = "#result == true"
)
public boolean deleteUserIfInactive(Long userId) {
    User user = userRepository.findById(userId);
    if (user != null && !user.isActive()) {
        userRepository.deleteById(userId);
        return true;
    }
    return false;
}
```

#### 参数说明

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| `name` | String | - | 要失效的缓存实例名称（必填） |
| `group` | String | `"default"` | 缓存组名称 |
| `key` | String | - | 缓存 key 表达式 |
| `condition` | String | - | 失效条件表达式 |
| `multi` | boolean | `false` | 是否批量失效 |

### 5. @CacheRefresh - 缓存刷新

定时刷新缓存，避免缓存过期时的大量请求穿透。

```java
@Cached(name = "config", expire = 3600)
@CacheRefresh(refresh = 1800, timeUnit = TimeUnit.SECONDS)
public SystemConfig getSystemConfig() {
    return configRepository.findLatest();
}
```

#### 参数说明

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| `refresh` | int | - | 刷新间隔时间（必填） |
| `timeUnit` | TimeUnit | `SECONDS` | 时间单位 |
| `expireRefreshAfterLastAccess` | int | `-1` | 最后访问后过期刷新时间 |
| `refreshLockTimeout` | int | `-1` | 刷新锁超时时间 |

### 6. @CachePenetrationProtect - 缓存穿透保护

防止缓存穿透，当查询不存在的数据时，缓存空值。

```java
@Cached(name = "user", expire = 300)
@CachePenetrationProtect(value = true, timeout = 5)
public User getUserById(Long userId) {
    return userRepository.findById(userId);
}
```

#### 参数说明

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| `value` | boolean | `true` | 是否启用缓存穿透保护 |
| `timeout` | int | `-1` | 保护超时时间 |
| `timeUnit` | TimeUnit | `SECONDS` | 超时时间单位 |

### 7. 完整使用示例

#### 7.1 两级缓存场景

```java
@Service
public class ProductService {

    @Cached(
        name = "product",
        cacheType = CacheType.MIXED,
        expire = 3600,        // 远程缓存 1 小时
        localExpire = 300,    // 本地缓存 5 分钟
        syncLocal = true,
        serialPolicy = "KRYO5"
    )
    public Product getProduct(Long productId) {
        return productRepository.findById(productId);
    }

    @CacheUpdate(
        name = "product",
        key = "'product:' + #product.id",
        value = "#product"
    )
    public Product updateProduct(Product product) {
        return productRepository.save(product);
    }

    @CacheInvalidate(name = "product", key = "'product:' + #productId")
    public void deleteProduct(Long productId) {
        productRepository.deleteById(productId);
    }
}
```

#### 7.2 分布式缓存场景

```java
@Service
public class UserService {

    @Cached(
        name = "user",
        cacheType = CacheType.REMOTE,
        expire = 1800,
        serialPolicy = "KRYO5"
    )
    public User getUser(Long userId) {
        return userRepository.findById(userId);
    }

    @Cached(
        name = "userList",
        key = "'users:' + #page + ':' + #size",
        expire = 300
    )
    public Page<User> getUserList(int page, int size) {
        return userRepository.findAll(PageRequest.of(page, size));
    }
}
```

#### 7.3 复杂业务场景

```java
@Service
public class OrderService {

    // 获取订单详情
    @Cached(
        name = "order",
        key = "'order:' + #orderId",
        expire = 1800,
        condition = "#orderId != null"
    )
    public Order getOrder(Long orderId) {
        return orderRepository.findById(orderId);
    }

    // 创建订单后清除用户订单列表缓存
    @CacheInvalidate(name = "userOrders", key = "'orders:' + #order.userId")
    public Order createOrder(Order order) {
        return orderRepository.save(order);
    }

    // 更新订单状态
    @CacheUpdate(
        name = "order",
        key = "'order:' + #orderId",
        value = "#result",
        condition = "#result != null"
    )
    @CacheInvalidate(name = "userOrders", key = "'orders:' + #userId")
    public Order updateOrderStatus(Long orderId, Long userId, OrderStatus status) {
        Order order = orderRepository.findById(orderId);
        if (order != null) {
            order.setStatus(status);
            return orderRepository.save(order);
        }
        return null;
    }

    // 获取用户订单列表（带分页）
    @Cached(
        name = "userOrders",
        key = "'orders:' + #userId + ':' + #page + ':' + #size",
        expire = 600
    )
    public List<Order> getUserOrders(Long userId, int page, int size) {
        return orderRepository.findByUserId(userId, PageRequest.of(page, size));
    }
}
```

### 8. 最佳实践

1. **合理设置过期时间**：根据数据更新频率设置合适的过期时间
2. **使用多级缓存**：热数据使用两级缓存提升性能
3. **选择合适的序列化**：`KRYO5` 性能最佳，`FASTJSON2` 兼容性好
4. **避免缓存雪崩**：为不同的 key 设置不同的过期时间
5. **监控缓存指标**：定期检查缓存命中率，优化缓存策略
6. **合理使用条件缓存**：只在必要时使用 `condition` 和 `postCondition`
7. **缓存 Key 设计**：使用清晰的命名规范，避免冲突
