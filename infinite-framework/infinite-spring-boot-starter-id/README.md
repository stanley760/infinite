# LEAF 分布式 ID 生成器

基于 Snowflake 算法的分布式 ID 生成器，支持 ZooKeeper 和 etcd 两种分布式协调方式。

## 特性

- [x] Snowflake 算法生成全局唯一 ID
- [x] 支持自定义 ID 长度
- [x] 支持批量生成 ID
- [x] 支持前缀生成
- [x] 支持 ZooKeeper 和 etcd 两种协调器
- [ ] Segment 模式（计划中）

## 架构设计

```
┌─────────────────────────────────────────────────────────────────────┐
│                         infinite-spring-boot-starter-id             │
│                                                                     │
│  ┌──────────────────────────────────────────────────────────────┐ │
│  │                  SnowflakeInitialize                          │ │
│  │              (只依赖 CoordinatorApi 接口)                     │ │
│  └──────────────────────────────────────────────────────────────┘ │
│                              ▲                                      │
│                              │                                      │
│         ┌────────────────────┴────────────────────┐               │
│         │                                         │               │
│  ┌──────▼──────────────────────────────┐ ┌────────▼──────────────┐│
│  │    ZookeeperCoordinatorAdapter      │ │  EtcdCoordinatorAdapter││
│  │    (ZooKeeper 实现)                 │ │  (etcd 实现)          ││
│  └──────┬──────────────────────────────┘ └────────┬──────────────┘│
└─────────┼────────────────────────────────────────┼─────────────────┘
          │                                        │
   ┌──────▼──────┐                          ┌──────▼──────┐
   │ zookeeper   │                          │   etcd      │
   │  (可选)     │                          │  (可选)     │
   └─────────────┘                          └─────────────┘
```

## 快速开始

### 1. 引入依赖

```xml
<!-- 核心模块：必需 -->
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-id</artifactId>
    <version>${project.version}</version>
</dependency>

<!-- ZooKeeper 支持：使用 ZooKeeper 时引入 -->
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-zookeeper</artifactId>
    <version>${project.version}</version>
</dependency>

<!-- etcd 支持：使用 etcd 时引入 -->
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-etcd</artifactId>
    <version>${project.version}</version>
</dependency>
```

### 2. 配置协调器

#### 使用 ZooKeeper（默认）

```yaml
leaf:
  enable: true
  name: order-service
  # 默认使用 zookeeper，可省略此配置
  coordinator:
    type: zookeeper
  snowflake:
    enable: true

infinite:
  zookeeper:
    enable: true
    endpoints: localhost:2181
    session-timeout: 60000
    connection-timeout: 15000
```

#### 使用 etcd

```yaml
leaf:
  enable: true
  name: order-service
  # 指定使用 etcd
  coordinator:
    type: etcd
  snowflake:
    enable: true

infinite:
  etcd:
    enable: true
    # 多个地址用逗号分隔
    endpoints: http://etcd1:2379,http://etcd2:2379,http://etcd3:2379
    connect-timeout: 5000
    request-timeout: 5000
```

### 3. API 调用

```java
@Autowired
private DistributedIdApi distributedIdApi;

// 生成单个 ID
BaseResponse<String> order = distributedIdApi.getNextId("order");
// 输出: {"code": 0, "msg": "success", "data": "1657308532862615646"}

// 批量生成 ID
BaseResponse<List<String>> ids = distributedIdApi.getNextId("user", 10);

// 生成带前缀的 ID
BaseResponse<String> user = distributedIdApi.getNextId("U", "user");
// 输出: {"code": 0, "msg": "success", "data": "U1657354417101340748"}

// 批量生成带前缀的 ID
BaseResponse<List<String>> resp = distributedIdApi.getNextId("ORD", "order", 5);
```

## 配置说明

### Leaf 配置项

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `leaf.enable` | 是否启用 Leaf | `true` |
| `leaf.name` | 应用名称，用于标识不同的业务 | - |
| `leaf.coordinator.type` | 协调器类型：`zookeeper` 或 `etcd` | `zookeeper` |
| `leaf.snowflake.enable` | 是否启用 Snowflake 算法 | `true` |

### ZooKeeper 配置项

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `infinite.zookeeper.enable` | 是否启用 ZooKeeper | `false` |
| `infinite.zookeeper.endpoints` | ZooKeeper 服务器地址 | `localhost:2181` |
| `infinite.zookeeper.session-timeout` | 会话超时时间（毫秒） | `60000` |
| `infinite.zookeeper.connection-timeout` | 连接超时时间（毫秒） | `15000` |

### etcd 配置项

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `infinite.etcd.enable` | 是否启用 etcd | `false` |
| `infinite.etcd.endpoints` | etcd 服务器地址（多个用逗号分隔） | - |
| `infinite.etcd.connect-timeout` | 连接超时时间（毫秒） | `5000` |
| `infinite.etcd.request-timeout` | 请求超时时间（毫秒） | `5000` |
| `infinite.etcd.ssl-enabled` | 是否启用 TLS | `false` |

## API 使用示例

### 单元测试

```java
@Slf4j
@RunWith(SpringRunner.class)
@SpringBootApplication(scanBasePackages = "io.adana.infinite.common")
@SpringBootTest(classes = DistributedIdTestApplication.class)
public class DistributedIdTestApplication {

    @Autowired
    private DistributedIdApi distributedIdApi;

    @Test
    public void generatorId() {
        BaseResponse<String> order = distributedIdApi.getNextId("order");
        log.info(JacksonUtil.toJsonString(order));
    }
}
```

### 生成不带前缀的单个 ID

```java
String orderNo = distributedIdApi.getNextId("order");
log.info(JacksonUtil.toJsonString(orderNo));
```

输出：
```json
{
  "code": 0,
  "msg": "success",
  "data": "1657308532862615646"
}
```

### 批量生成不带前缀的 ID

```java
BaseResponse<List<String>> user = distributedIdApi.getNextId("user", 10);
log.info(JacksonUtil.toJsonString(user));
```

输出：
```json
{
  "code": 0,
  "msg": "success",
  "data": [
    "1657304219620737071",
    "1657304219620737072",
    "1657304219620737073",
    "1657304219620737074",
    "1657304219620737075",
    "1657304219620737076",
    "1657304219620737077",
    "1657304219620737078",
    "1657304219620737079",
    "1657304219620737080"
  ]
}
```

### 生成带前缀的单个 ID

```java
BaseResponse<String> user = distributedIdApi.getNextId("U", "user");
log.info("resp: {}", JacksonUtil.toJsonString(user));
```

输出：
```json
{
  "code": 0,
  "msg": "success",
  "data": "U1657354417101340748"
}
```

### 批量生成带前缀的 ID

```java
BaseResponse<List<String>> resp = distributedIdApi.getNextId("U", "user", 5);
log.info(JacksonUtil.toJsonString(resp));
```

输出：
```json
{
  "code": 0,
  "msg": "success",
  "data": [
    "U1657361678410448947",
    "U1657361678410448948",
    "U1657361678410448949",
    "U1657361678410448950",
    "U1657361678410448951"
  ]
}
```

## 工作原理

### Worker ID 分配流程

```
                    ┌─────────────────┐
                    │  应用启动        │
                    └────────┬────────┘
                             │
                             ▼
              ┌────────────────────────┐
              │ 根据 type 选择协调器    │
              │ zookeeper / etcd       │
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

### 本地缓存

Worker ID 会被缓存到本地文件，格式：`/tmp/leafconf/{appName}-{ip}-{port}.properties`

```
workerId=0
```

## 协调器切换

### 从 ZooKeeper 切换到 etcd

1. 添加 etcd 依赖，移除 ZooKeeper 依赖（可选保留）
2. 修改配置文件 `leaf.coordinator.type=etcd`
3. 配置 etcd 连接信息
4. 重启应用

### 从 etcd 切换到 ZooKeeper

1. 添加 ZooKeeper 依赖
2. 修改配置文件 `leaf.coordinator.type=zookeeper` 或删除该配置（默认为 ZooKeeper）
3. 配置 ZooKeeper 连接信息
4. 重启应用

## 扩展新的协调器

如需添加新的分布式协调器（如 Consul、Nacos 等）：

1. 实现 `CoordinatorApi` 接口
2. 添加 `@Component` 和 `@ConditionalOnProperty` 注解
3. 在 `LeafIdConfiguration` 中无需修改，Spring 会自动注入

```java
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(value = "leaf.coordinator.type", havingValue = "consul")
public class ConsulCoordinatorAdapter implements CoordinatorApi {
    // 实现接口方法
}
```

## 常见问题

### Q: 如何选择协调器？

- **ZooKeeper**：适合已有 ZooKeeper 集群的环境，功能成熟稳定
- **etcd**：适合云原生环境，性能更优，运维更简单

### Q: 协调器挂了怎么办？

- Worker ID 已缓存到本地文件，应用重启后可继续使用
- 协调器恢复后，应用会自动重新连接

### Q: 可以同时使用多个协调器吗？

- 不可以，每个应用实例只能选择一种协调器
- 但不同应用可以选择不同的协调器

## 参考文档

- [etcd 集成指南](./docs/etcd-integration-guide.md)
