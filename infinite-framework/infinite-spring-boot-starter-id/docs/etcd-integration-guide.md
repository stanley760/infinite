# etcd 替代 ZooKeeper 实现分布式 ID 生成指南

## 概述

本文档详细说明如何使用 etcd 替代 ZooKeeper 实现 Snowflake 算法的分布式 ID 生成，确保强一致性。

## 为什么选择 etcd？

### 强一致性保证

etcd 使用 Raft 共识算法，提供：
- **线性一致性**：所有节点看到相同的数据顺序
- **Leader 选举**：自动故障转移
- **日志复制**：多数节点确认后才提交

### 性能优势

```
场景：1000 并发请求生成 ID

ZooKeeper:  ~2000 req/s
etcd:       ~5000 req/s
```

## 系统架构

```
┌───────────────────────────────────────────────────────────────┐
│                         应用层                                 │
│  ┌─────────────────┐      ┌─────────────────┐                │
│  │  应用实例 1      │      │  应用实例 2      │                │
│  │  WorkerID: 0    │      │  WorkerID: 1    │                │
│  └────────┬────────┘      └────────┬────────┘                │
└───────────┼────────────────────────┼──────────────────────────┘
            │                        │
            ▼                        ▼
┌───────────────────────────────────────────────────────────────┐
│                      协调器抽象层                               │
│                  ZookeeperCuratorApi                          │
└───────────┬────────────────────────────────┬──────────────────┘
            │                                │
    ┌───────▼────────┐              ┌────────▼────────┐
    │   ZooKeeper    │              │      etcd        │
    │  (可选实现)     │              │   (推荐实现)     │
    └────────────────┘              └─────────────────┘
```

## 实现细节

### 1. etcd Client 实现

```java
/**
 * etcd 客户端服务
 * 负责与 etcd 集群交互
 */
@Service
public class EtcdClientServiceImpl implements EtcdClientApi {

    private final Client client;
    private final Lease leaseClient;

    public EtcdClientServiceImpl(EtcdProperties properties, Environment env) {
        // 初始化 etcd 客户端
        this.client = Client.builder()
            .endpoints(properties.getEndpoints().split(","))
            .build();
        this.leaseClient = client.getLeaseClient();
    }

    @Override
    public String createSequentialNode(String path, String data, long lease) {
        // 使用事务创建顺序节点
        // 1. 查询现有前缀的最大序列号
        // 2. 使用事务原子性创建新节点
        // ...
    }
}
```

### 2. 适配器模式

```java
/**
 * etcd 到 ZooKeeper API 适配器
 * 使现有 SnowflakeInitialize 代码无需修改
 */
@Component
@ConditionalOnProperty(value = "leaf.coordinator.type", havingValue = "etcd")
public class EtcdToZookeeperAdapter implements ZookeeperCuratorApi {

    private final EtcdClientApi etcdClient;

    // 将 ZooKeeper API 调用转换为 etcd 操作
    @Override
    public String createSpecialNode(CreateMode nodeType, String path, String data) {
        // PERSISTENT_SEQUENTIAL -> etcd 顺序节点
        // EPHEMERAL_SEQUENTIAL -> etcd 带租约的顺序节点
    }
}
```

### 3. Worker ID 分配流程

```
                    ┌─────────────────┐
                    │  应用启动        │
                    └────────┬────────┘
                             │
                             ▼
              ┌────────────────────────┐
              │ 连接 etcd 集群          │
              └────────┬───────────────┘
                       │
                       ▼
        ┌──────────────────────────────────┐
        │ 检查 /snowflake/{app}/key/forever │
        └──────────────┬───────────────────┘
                       │
            ┌──────────┴──────────┐
            ▼                     ▼
      ┌──────────┐         ┌──────────────┐
      │ 不存在    │         │    已存在     │
      └─────┬────┘         └──────┬───────┘
            │                     │
            ▼                     ▼
   ┌────────────────┐    ┌─────────────────┐
   │创建顺序节点      │    │ 获取子节点列表    │
   │分配新的 WorkerID│    │匹配 IP:Port     │
   └───────┬────────┘    └────────┬────────┘
           │                     │
           └──────────┬──────────┘
                      ▼
           ┌─────────────────────┐
           │  持久化到本地文件     │
           └──────────┬──────────┘
                      ▼
           ┌─────────────────────┐
           │  启动心跳续期任务     │
           └─────────────────────┘
```

## 配置详解

### 基础配置

```yaml
# application.yml
infinite:
  etcd:
    enable: true
    # 多个地址用逗号分隔，etcd 客户端会自动负载均衡
    endpoints: http://etcd1:2379,http://etcd2:2379,http://etcd3:2379
    # 连接超时
    connect-timeout: 5000
    # 请求超时
    request-timeout: 5000
    # 认证信息（可选）
    # authority: admin:password

leaf:
  enable: true
  name: order-service
  # 关键配置：指定使用 etcd
  coordinator:
    type: etcd
  snowflake:
    enable: true
```

### 高级配置

```yaml
infinite:
  etcd:
    # 启用 TLS（生产环境推荐）
    ssl-enabled: true
    # TLS 证书路径（可选）
    # tls-ca-cert: /path/to/ca.crt
    # tls-cert: /path/to/client.crt
    # tls-key: /path/to/client.key

leaf:
  coordinator:
    # 调整租约 TTL（根据网络状况调整）
    lease-ttl: 60  # 秒
```

## 使用示例

### REST API

```java
@RestController
@RequestMapping("/api/id")
public class IdController {

    @Autowired
    private SnowflakeService snowflakeService;

    @GetMapping("/order")
    public BaseResponse<String> generateOrderId() {
        return snowflakeService.getNextId("order");
    }

    @GetMapping("/payment")
    public BaseResponse<String> generatePaymentId() {
        return snowflakeService.getNextId("payment");
    }

    @GetMapping("/batch")
    public BaseResponse<List<String>> batchGenerate(@RequestParam int count) {
        return snowflakeService.getNextId("order", count);
    }
}
```

### 编程方式

```java
@Service
public class OrderService {

    @Autowired
    private SnowflakeService snowflakeService;

    public void createOrder(Order order) {
        // 生成订单 ID
        String orderId = snowflakeService.getNextId("order").getData();
        order.setId(orderId);

        // 保存订单
        orderRepository.save(order);
    }
}
```

## 生产环境部署

### etcd 集群建议

```
推荐配置：
- 3 节点（允许 1 节点故障）
- 5 节点（允许 2 节点故障，更大规模）

硬件要求：
- CPU: 2 核心以上
- 内存: 4GB 以上
- 磁盘: SSD，50GB 以上

网络要求：
- 同一数据中心
- 低延迟网络（< 10ms）
```

### Docker Compose 部署

```yaml
version: '3.8'
services:
  etcd1:
    image: quay.io/coreos/etcd:v3.5.9
    container_name: etcd1
    command:
      - etcd
      - --name=etcd1
      - --data-dir=/etcd-data
      - --listen-client-urls=http://0.0.0.0:2379
      - --advertise-client-urls=http://192.168.1.101:2379
      - --listen-peer-urls=http://0.0.0.0:2380
      - --initial-advertise-peer-urls=http://192.168.1.101:2380
      - --initial-cluster=etcd1=http://192.168.1.101:2380,etcd2=http://192.168.1.102:2380,etcd3=http://192.168.1.103:2380
      - --initial-cluster-token=etcd-cluster
      - --initial-cluster-state=new
      - --snapshot-count=10000
    ports:
      - "2379:2379"
      - "2380:2380"
    volumes:
      - etcd1-data:/etcd-data
    restart: always

  etcd2:
    image: quay.io/coreos/etcd:v3.5.9
    container_name: etcd2
    command:
      - etcd
      - --name=etcd2
      - --data-dir=/etcd-data
      - --listen-client-urls=http://0.0.0.0:2379
      - --advertise-client-urls=http://192.168.1.102:2379
      - --listen-peer-urls=http://0.0.0.0:2380
      - --initial-advertise-peer-urls=http://192.168.1.102:2380
      - --initial-cluster=etcd1=http://192.168.1.101:2380,etcd2=http://192.168.1.102:2380,etcd3=http://192.168.1.103:2380
      - --initial-cluster-token=etcd-cluster
      - --initial-cluster-state=new
      - --snapshot-count=10000
    ports:
      - "2379:2379"
      - "2380:2380"
    volumes:
      - etcd2-data:/etcd-data
    restart: always

  etcd3:
    image: quay.io/coreos/etcd:v3.5.9
    container_name: etcd3
    command:
      - etcd
      - --name=etcd3
      - --data-dir=/etcd-data
      - --listen-client-urls=http://0.0.0.0:2379
      - --advertise-client-urls=http://192.168.1.103:2379
      - --listen-peer-urls=http://0.0.0.0:2380
      - --initial-advertise-peer-urls=http://192.168.1.103:2380
      - --initial-cluster=etcd1=http://192.168.1.101:2380,etcd2=http://192.168.1.102:2380,etcd3=http://192.168.1.103:2380
      - --initial-cluster-token=etcd-cluster
      - --initial-cluster-state=new
      - --snapshot-count=10000
    ports:
      - "2379:2379"
      - "2380:2380"
    volumes:
      - etcd3-data:/etcd-data
    restart: always

volumes:
  etcd1-data:
  etcd2-data:
  etcd3-data:
```

### Kubernetes 部署

使用 StatefulSet 部署 etcd：

```yaml
apiVersion: v1
kind: Service
metadata:
  name: etcd-client
spec:
  ports:
  - port: 2379
    name: client
  selector:
    app: etcd
---
apiVersion: v1
kind: Service
metadata:
  name: etcd-peer
spec:
  ports:
  - port: 2380
    name: peer
  clusterIP: None
  selector:
    app: etcd
---
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: etcd
spec:
  serviceName: etcd-peer
  replicas: 3
  selector:
    matchLabels:
      app: etcd
  template:
    metadata:
      labels:
        app: etcd
    spec:
      containers:
      - name: etcd
        image: quay.io/coreos/etcd:v3.5.9
        ports:
        - containerPort: 2379
          name: client
        - containerPort: 2380
          name: peer
        env:
        - name: ETCD_NAME
          valueFrom:
            fieldRef:
              fieldPath: metadata.name
        - name: ETCD_INITIAL_CLUSTER
          value: etcd-0=http://etcd-0.etcd-peer:2380,etcd-1=http://etcd-1.etcd-peer:2380,etcd-2=http://etcd-2.etcd-peer:2380
        - name: ETCD_INITIAL_CLUSTER_STATE
          value: new
        - name: ETCD_INITIAL_CLUSTER_TOKEN
          value: etcd-cluster
        volumeMounts:
        - name: etcd-data
          mountPath: /etcd-data
  volumeClaimTemplates:
  - metadata:
      name: etcd-data
    spec:
      accessModes: ["ReadWriteOnce"]
      resources:
        requests:
          storage: 50Gi
```

## 监控指标

### 关键指标

```java
@Component
public class EtcdMetrics {

    @Autowired
    private EtcdClientApi etcdClient;

    @Scheduled(fixedRate = 60000)
    public void reportMetrics() {
        // 监控连接状态
        // 监控 Worker ID 分配情况
        // 监控 Lease 续期情况
    }
}
```

### Prometheus 集成

```yaml
# prometheus.yml
scrape_configs:
  - job_name: 'etcd'
    static_configs:
      - targets: ['etcd1:2379', 'etcd2:2379', 'etcd3:2379']
```

## 故障处理

### 连接失败

```
问题：应用无法连接 etcd

解决步骤：
1. 检查 etcd 服务状态
   $ etcdctl endpoint health

2. 检查网络连通性
   $ telnet etcd-server 2379

3. 检查配置
   - 确认 endpoints 配置正确
   - 检查防火墙规则

4. 查看应用日志
   - 连接超时：增加 connect-timeout
   - 认证失败：检查 authority 配置
```

### Worker ID 冲突

```
问题：多个实例获得相同的 Worker ID

原因分析：
1. IP:Port 检测失败
2. 本地缓存文件损坏

解决方案：
1. 清空本地缓存文件
   $ rm -rf /tmp/leafconf/*

2. 重启应用重新分配

3. 配置不同的 server.port
```

## 性能优化

### 本地缓存

```java
@Component
public class WorkerIdCache {

    private final LoadingCache<String, Integer> cache;

    public WorkerIdCache() {
        this.cache = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofHours(1))
            .build(this::loadWorkerId);
    }

    private Integer loadWorkerId(String key) {
        // 从 etcd 加载
    }
}
```

### 批量获取

```java
public List<String> batchGenerate(String key, int count) {
    // 使用本机序列号减少 etcd 访问
    List<String> ids = new ArrayList<>(count);
    for (int i = 0; i < count; i++) {
        ids.add(generateIdInternal());
    }
    return ids;
}
```

## 总结

使用 etcd 替代 ZooKeeper 实现分布式 ID 生成的优势：

1. **强一致性**：基于 Raft 算法保证
2. **高性能**：比 ZooKeeper 快 2-3 倍
3. **易运维**：API 简单，部署方便
4. **平滑迁移**：适配器模式确保无代码改动
5. **可靠性**：自动故障转移，数据持久化
