## 分布式锁
#### features:
<ol>
    <li>采用策略模式分别实现redis、redisson、zookeeper的分布式</li>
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
      lockService: io.adana.infinite.framework.lock.service.RedisLockServiceImpl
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

#### 3. 使用注解@DistributedLock给业务代码赋能
```java
@DistributedLock(value = "pushOrder", names = {"#params.id"}, expire = 5000, lockReleaseAutomatically = true)
public void pushOrder(OrderParams params) {
    
}
```