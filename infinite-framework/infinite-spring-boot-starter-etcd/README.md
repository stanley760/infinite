# infinite-spring-boot-starter-etcd

etcd 分布式协调 Spring Boot Starter，可以作为 ZooKeeper 的替代方案用于 Snowflake 分布式 ID 生成。

## 特性

- **强一致性保证**：基于 etcd 的 Raft 共识算法，提供强一致性保证
- **高性能**：相比 ZooKeeper 具有更好的性能表现
- **简单易用**：API 设计简洁，配置简单
- **兼容 ZooKeeper API**：提供适配层，可以无缝替换 ZooKeeper
- **动态服务发现**：支持服务注册与发现
- **分布式锁**：基于 etcd 实现分布式锁
- **配置中心**：支持配置的集中管理和动态推送

## 与 ZooKeeper 对比

| 特性 | ZooKeeper | etcd |
|------|-----------|------|
| 一致性协议 | ZAB | Raft |
| API 复杂度 | 复杂 | 简单 (HTTP/gRPC) |
| 性能 | 较低 | 较高 |
| 运维复杂度 | 高 | 中 |
| Watch 机制 | 有 | 有 (Watch) |
| TTL/临时节点 | 有 | 有 (Lease) |
| 事务支持 | 有 | 有 (Txn) |
| 学习曲线 | 陡峭 | 平缓 |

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

### 3. 使用示例

```java
@RestController
public class TestController {

    @Autowired
    private SnowflakeService snowflakeService;

    @GetMapping("/id")
    public String generateId() {
        return snowflakeService.getNextId("order");
    }
}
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
