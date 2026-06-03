# infinite-spring-boot-starter-etcd

etcd 分布式协调 Spring Boot Starter，基于 etcd 原生特性设计，提供企业级分布式协调能力。

## 🎯 核心特性

- **Async-first API**：所有操作返回 `CompletableFuture`，高性能异步编程模型
- **etcd 原生语义**：put/get/delete/prefix operations，符合 etcd 设计理念
- **Watch 机制**：实时监控 key 变化，支持单键和前缀监听
- **Transaction 支持**：原子性 Compare-and-Swap 操作，保证分布式一致性
- **Lease 自动续期**：后台自动维护 Lease 生命周期，避免节点丢失
- **Metrics 监控**：内置指标收集（操作计数、延迟追踪、错误统计）
- **配置验证**：启动时自动校验配置合法性，提前发现问题
- **异常分类**：按类别组织异常码，快速定位问题根因
- **向后兼容**：保留旧 API（@Deprecated），平滑迁移无侵入

## 特性

- **强一致性保证**：基于 etcd 的 Raft 共识算法，提供强一致性保证
- **高性能**：相比 ZooKeeper 具有更好的性能表现
- **简单易用**：API 设计简洁，配置简单
- **兼容 ZooKeeper API**：提供适配层，可以无缝替换 ZooKeeper
- **动态服务发现**：支持服务注册与发现
- **分布式锁**：基于 etcd 实现分布式锁
- **配置中心**：支持配置的集中管理和动态推送

## 📊 与 ZooKeeper 对比

| 特性 | ZooKeeper | etcd |
|------|-----------|------|
| 一致性协议 | ZAB | Raft |
| API 风格 | 阻塞同步 | 异步非阻塞 (CompletableFuture) |
| 数据模型 | 树形目录 | 扁平 Key-Value |
| Watch 机制 | 一次性触发 | 持续监听 |
| Lease/TTL | 临时节点 | Lease + 自动续期 |
| Transaction | 不支持 | 支持 (CAS 操作) |
| 性能 | 较低 | 较高 |
| 运维复杂度 | 高 | 中 |
| 学习曲线 | 陡峭 | 平缓 |
| 云原生支持 | 一般 | 优秀 (Kubernetes 标配) |

## 快速开始

### 1. 添加依赖

```xml
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-id</artifactId>
</dependency>
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-etcd</artifactId>
</dependency>
```

### 2. 配置文件

```yaml
infinite:
  etcd:
    enable: true
    endpoints: http://localhost:2379
    connect-timeout: 5000
    request-timeout: 5000

leaf:
  enable: true
  name: my-app
  coordinator:
    type: etcd
  snowflake:
    enable: true
```

### 3. API 使用示例

#### 基础 KV 操作
```java
@Autowired
private EtcdClientApi etcdClient;

// PUT 操作
CompletableFuture<KeyValue> putFuture = etcdClient.put("/config/app-version", "1.0.0");
putFuture.thenAccept(kv -> {
    log.info("Put success: key={}, revision={}", kv.getKey(), kv.getRevision());
});

// GET 操作
CompletableFuture<KeyValue> getFuture = etcdClient.get("/config/app-version");
getFuture.thenAccept(kv -> {
    if (kv != null) {
        log.info("Got value: {}", kv.getValue());
    }
});

// DELETE 操作
etcdClient.delete("/config/temp-key").thenRun(() -> {
    log.info("Delete success");
});
```

#### Watch 机制
```java
// Watch 单个 key
String watchId = etcdClient.watchKey("/config/app-version", event -> {
    log.info("Config changed: {} -> {}", 
        event.getPrevValue(), 
        event.getValue()
    );
}).get();

// Watch 前缀（监控整个目录）
etcdClient.watchPrefix("/services/", event -> {
    if (event.getEventType() == WatchEvent.EventType.PUT) {
        log.info("New service registered: {}", event.getKey());
    } else {
        log.info("Service removed: {}", event.getKey());
    }
}).get();

// 取消 Watch
etcdClient.cancelWatch(watchId).get();
```

#### Transaction (CAS)
```java
// Compare-and-Swap
EtcdTransaction txn = EtcdTransaction.createCompareAndSwap(
    "/counter",      // key
    "100",           // 期望当前值
    "101"            // 新值
);

boolean success = etcdClient.executeTransaction(txn).get();
if (success) {
    log.info("CAS succeeded");
} else {
    log.warn("CAS failed - value was modified");
}
```

#### Lease 自动续期
```java
// 创建 Lease 并启动自动续期
Long leaseId = etcdClient.grantLease(30).get(); // 30秒 TTL
String renewalTaskId = etcdClient.startAutoRenewal(leaseId).get();

// 创建带 Lease 的节点（临时节点）
etcdClient.putWithLease("/services/worker-1", "metadata", leaseId).get();

// 应用关闭时清理
@PreDestroy
public void cleanup() {
    etcdClient.stopAutoRenewal(renewalTaskId).join();
    etcdClient.revokeLease(leaseId).join();
}
```

#### Metrics 监控
```java
@Autowired
private EtcdMetricsCollector metricsCollector;

// 获取指标快照
EtcdMetricsSnapshot snapshot = metricsCollector.getMetricsSnapshot();

log.info("Operations: total={}, errors={}, retries={}", 
    snapshot.getTotalOperations(), 
    snapshot.getErrorCount(), 
    snapshot.getRetryCount()
);

log.info("Performance: avgLatency={}ms, maxLatency={}ms", 
    snapshot.getAvgLatencyMs(), 
    snapshot.getMaxLatencyMs()
);
```

## 配置说明

### etcd 基础配置

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `infinite.etcd.enable` | 是否启用 etcd | `false` |
| `infinite.etcd.endpoints` | etcd 服务器地址 | - |
| `infinite.etcd.connect-timeout` | 连接超时（毫秒） | `5000` |
| `infinite.etcd.request-timeout` | 请求超时（毫秒） | `5000` |
| `infinite.etcd.idle-timeout` | 空闲超时（毫秒） | `30000` |
| `infinite.etcd.ssl-enabled` | 是否启用 SSL | `false` |
| `infinite.etcd.authority` | 认证信息（user:pass） | - |
| `infinite.etcd.lease-ttl` | 租约 TTL（秒） | `30` |

### Leaf 协调器配置

| 配置项 | 说明 | 可选值 |
|--------|------|--------|
| `leaf.coordinator.type` | 协调器类型 | `zookeeper`, `etcd` |
| `leaf.coordinator.lease-ttl` | 临时节点租约 TTL（秒） | 数字 |

## 架构设计

```
┌─────────────────────────────────────────────────────────────┐
│                    Application Layer                         │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐       │
│  │ SnowflakeId  │  │ Segment ID   │  │ Distributed  │       │
│  │ Generator    │  │ Generator    │  │ Lock         │       │
│  └──────────────┘  └──────────────┘  └──────────────┘       │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                  Coordinator Abstraction Layer               │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  ZookeeperCuratorApi (Interface)                    │   │
│  └─────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
          │                                    │
          ▼                                    ▼
┌──────────────────┐              ┌──────────────────────┐
│ ZooKeeper Impl   │              │ etcd Impl            │
│ ┌──────────────┐ │              │ ┌──────────────────┐ │
│ │ ZkCurator    │ │              │ │ EtcdClient       │ │
│ │ Service      │ │              │ │ Service          │ │
│ └──────────────┘ │              │ └──────────────────┘ │
└──────────────────┘              └──────────────────────┘
```

## 工作原理

### Worker ID 分配流程

1. **应用启动**：连接 etcd 集群
2. **检查父节点**：检查 `/snowflake/{app}/{key}/forever` 是否存在
3. **获取或分配 Worker ID**：
   - 如果是首次启动，创建顺序节点获取 Worker ID
   - 如果已存在，读取已有节点列表，匹配当前 IP:Port 获取 Worker ID
4. **本地缓存**：将 Worker ID 持久化到本地文件
5. **心跳维持**：定时更新 etcd 中的节点数据（带租约自动续期）

### etcd 与 ZooKeeper 映射

| ZooKeeper | etcd |
|-----------|------|
| `PERSISTENT` | 普通 KV（无租约） |
| `PERSISTENT_SEQUENTIAL` | 顺序 KV（key + 序号） |
| `EPHEMERAL` | 带 Lease 的 KV |
| `EPHEMERAL_SEQUENTIAL` | 带 Lease 的顺序 KV |
| `getChildren(path)` | `get(prefix)` |
| `exists(path)` | `get(key)` |
| `watch` | `watch` |

## 部署建议

### etcd 集群部署

推荐使用 3 或 5 节点的 etcd 集群：

```yaml
# docker-compose.yml
version: '3'
services:
  etcd1:
    image: quay.io/coreos/etcd:v3.5.0
    command:
      - etcd
      - --name=etcd1
      - --data-dir=/etcd-data
      - --listen-client-urls=http://0.0.0.0:2379
      - --advertise-client-urls=http://etcd1:2379
      - --listen-peer-urls=http://0.0.0.0:2380
      - --initial-advertise-peer-urls=http://etcd1:2380
      - --initial-cluster=etcd1=http://etcd1:2380,etcd2=http://etcd2:2380,etcd3=http://etcd3:2380
      - --initial-cluster-token=etcd-cluster
      - --initial-cluster-state=new
    ports:
      - "2379:2379"
      - "2380:2380"
    volumes:
      - etcd1-data:/etcd-data

  # etcd2, etcd3 配置类似...
```

### 性能调优

1. **网络延迟**：etcd 对网络延迟敏感，建议部署在同一可用区
2. **磁盘 I/O**：etcd 写入频繁，建议使用 SSD
3. **监控指标**：
   - `etcd_disk_wal_fsync_duration_seconds`
   - `etcd_network_peer_round_trip_time_seconds`
   - `etcd_server_leader_changes_total`

## 故障恢复

### etcd 节点故障

- Raft 保证多数节点存活即可正常工作
- 自动选举新的 Leader
- 应用层自动重连

### 应用实例故障

- etcd Lease 过期后自动清理临时节点
- 其他实例不受影响
- 重启后重新分配 Worker ID（优先使用已有）

## 常见问题

### 1. 连接 etcd 失败

检查配置：
```yaml
infinite:
  etcd:
    endpoints: http://etcd-server:2379  # 确认地址正确
```

### 2. Worker ID 冲突

- 确保每个实例的 IP:Port 组合唯一
- 检查本地缓存文件是否正确

### 3. 性能问题

- 调整心跳间隔
- 使用本地缓存减少 etcd 访问
- 监控 etcd 集群健康状态

## 迁移指南

### 从 ZooKeeper 迁移到 etcd

1. **添加 etcd 依赖**
2. **修改配置**：`leaf.coordinator.type=etcd`
3. **配置 etcd 地址**：`infinite.etcd.endpoints`
4. **无需修改代码**：API 兼容层确保平滑迁移

### 回滚到 ZooKeeper

只需修改配置：`leaf.coordinator.type=zookeeper`

## 参考资料

- [etcd 官方文档](https://etcd.io/docs/)
- [Jetcd Java Client](https://github.com/etcd-io/jetcd)
- [Raft 算法论文](https://raft.github.io/)
