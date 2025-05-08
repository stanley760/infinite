## 分布式缓存

- [ ] 提供统一的API访问Cache，并可通过注解创建并配置Cache实例
- [ ] 通过注解实现声明式的方法缓存，支持TTL和两级缓存
- [ ] 增加了对 Lettuce 客户端的支持
- [ ] 增加了对 Redisson 客户端的支持
- [ ] 分布式多级缓存场景，缓存更新后，自动让所有的local cache失效
- [ ] 支持异步Cache API
- [ ] 缓存指标监控


## yml配置
```yaml
infinite:
  cache:
    local:
      type: caffeine
      
    remote:
```