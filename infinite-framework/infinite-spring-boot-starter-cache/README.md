## 分布式缓存

- [x] ~~提供统一的API访问Cache，并可通过注解创建并配置Cache实例~~
- [x] ~~通过注解实现声明式的方法缓存，支持TTL和两级缓存~~
- [x] ~~增加了对 jedis 客户端的支持~~
- [x] ~~增加了对 Lettuce 客户端的支持~~
- [ ] 增加了对 Redisson 客户端的支持
- [x] ~~分布式多级缓存场景，缓存更新后，自动让所有的local cache失效~~
- [x] ~~支持异步Cache API~~
- [x] ~~缓存指标监控~~
- [ ] 增加对不同类型缓存对应的锁实现，保证缓存的每个操作都是线程安全的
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
      
      user:   # 用户组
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
## javaConfig 配置



## 注解使用指北