## 分布式锁
#### features:
<ol>
    <li>采用策略模式分别实现redis、redisson、zookeeper、etcd的分布式</li>
    <li>使用aop实现java注解+ yaml配置快速上手</li>
</ol>


### zookeeper 实现分布式锁
#### 1. 引入依赖

```xml
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-lock</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```
#### 2.配置yml
```yaml
infinite:
  distributed:
    lock:
      name: lock-name-001       # 使用模块名称即可
      expire: 30000             # 默认过期时间为30s
      acquireLockTimeout: 3000  # 获取锁超时时间, 默认时间为3s
      retryTimes: 5             # 重试次数, 默认值：5次
      retryIntervalTimeout: 200 # 重试轮训超时时间, 默认值： 200ms
      lockService: io.adana.infinite.framework.lock.service.RedisLockServiceImpl # 锁服务实现类
```
##### 2.1 使用zookeeper分布式锁需要额外配置
```yaml
infinite:
  zookeeper:
    nodes: 192.168.1.1:2181,192.168.1.2:2181,192.168.1.3:2181
```
引入infinite-spring-boot-start-zookeeper:
```xml
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-zookeeper</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```
##### 2.2 使用 redis或者redisson分布式锁额外配置

```yaml
spring:
  redis:
    database: 0
    # Redis服务器地址 写你的ip
    host: 127.0.0.1
    # Redis服务器连接端口
    port: 6379
    # Redis服务器连接密码（默认为空）
    password:
    # 连接池最大连接数（使用负值表示没有限制  类似于mysql的连接池
    jedis:
      pool:
        max-active: 200
        # 连接池最大阻塞等待时间（使用负值表示没有限制） 表示连接池的链接拿完了 现在去申请需要等待的时间
        max-wait: -1
        # 连接池中的最大空闲连接
        max-idle: 10
        # 连接池中的最小空闲连接
        min-idle: 0
    # 连接超时时间（毫秒） 去链接redis服务端
    timeout: 6000

```
##### 2.3 使用 Etcd 分布式锁需要额外配置
```yaml
infinite:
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
```
引入 infinite-spring-boot-starter-etcd:
```xml
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-etcd</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```
#### 3. 使用注解@DistributedLock给业务代码赋能
```java
@DistributedLock(value = "pushOrder", names = {"#params.id"}, expire = 5000, lockReleaseAutomatically = true)
public void pushOrder(OrderParams params) {

}
```

## 使用说明

### 1. 引入依赖

根据需要选择引入以下依赖：

#### 使用 Redis 锁
```xml
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-lock</artifactId>
</dependency>
```

#### 使用 Redisson 锁
```xml
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-lock</artifactId>
</dependency>
```

#### 使用 ZooKeeper 锁
```xml
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-lock</artifactId>
</dependency>
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-zookeeper</artifactId>
</dependency>
```

#### 使用 Etcd 锁
```xml
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-lock</artifactId>
</dependency>
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-etcd</artifactId>
</dependency>
```

### 2. 配置

#### 使用 ZooKeeper 锁
```yaml
infinite:
  zookeeper:
    nodes: 127.0.0.1:2181
  lock:
    lock-service: io.adana.infinite.framework.lock.service.ZookeeperLockServiceImpl
```

#### 使用 Etcd 锁
```yaml
infinite:
  etcd:
    endpoints: http://localhost:2379,http://localhost:2380
  lock:
    lock-service: io.adana.infinite.framework.lock.service.EtcdLockServiceImpl
```