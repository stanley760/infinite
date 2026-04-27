### 4. 限流规则说明（Nacos 中配置 JSON）

```
todo
#灰度发布支持 - 基于权重的路由
#路由缓存 - Redis 持久化
#告警通知 - 路由变更钉钉/企业微信通知
#审计日志 - 记录所有路由操作
```

**路由级别限流**（dataId: `infinite-gateway-gw-flow-rules`）：
```json
[
  {
    "resource": "infinite-system-biz",  // 对应 Gateway 路由 ID
    "resourceMode": 0,                  // 0=路由ID, 1=API分组
    "grade": 1,                         // 1=QPS, 0=并发线程数
    "count": 100,                       // 阈值：100 QPS
    "intervalSec": 1,
    "burst": 20,                        // 允许突发流量
    "controlBehavior": 0                // 0=直接拒绝, 1=排队等待
  }
]
```

**API 分组限流**（更细粒度，按 URL pattern）：
```json
// gw-api-rules
[
  {
    "apiName": "user-api",
    "predicateItems": [
      { "pattern": "/system/user/**", "matchStrategy": 1 }
    ]
  }
]

// gw-flow-rules 中引用 API 分组
[
  {
    "resource": "user-api",
    "resourceMode": 1,
    "count": 50,
    "grade": 1
  }
]
```
