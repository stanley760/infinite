# LEAF 分布式 ID 生成器

基于 Snowflake 算法的分布式 ID 生成器，支持 ZooKeeper 和 etcd 两种分布式协调方式。

## 特性

- [x] Snowflake 算法生成全局唯一 ID
- [x] Segment 号段模式（基于数据库）
- [x] 支持自定义 ID 长度
- [x] 支持批量生成 ID
- [x] 支持前缀生成
- [x] 支持 ZooKeeper 和 etcd 两种协调器
- [x] 双 Buffer 预加载机制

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
infinite:
  id:
    enable: true
    name: order-service
    # 默认使用 zookeeper，可省略此配置
    coordinator:
      type: zookeeper
    snowflake:
      enable: true
  zookeeper:
    enable: true
    endpoints: localhost:2181
    session-timeout: 60000
    connection-timeout: 15000
```

#### 使用 etcd

```yaml
infinite:
  id:
    enable: true
    name: order-service
    # 指定使用 etcd
    coordinator:
      type: etcd
    snowflake:
      enable: true
  etcd:
    enable: true
    # 多个地址用逗号分隔
    endpoints: http://etcd1:2379,http://etcd2:2379,http://etcd3:2379
    connect-timeout: 5000
    request-timeout: 5000
```

### 3. API 调用

#### Snowflake 模式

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

#### Segment 模式

```java
@Autowired
private DistributedIdApi distributedIdApi;

// 生成单个 ID
BaseResponse<String> order = distributedIdApi.getNextId("order");
// 输出: {"code": 0, "msg": "success", "data": "1001"}

// 批量生成 ID
BaseResponse<List<String>> ids = distributedIdApi.getNextId("user", 10);

// 生成带前缀的 ID
BaseResponse<String> user = distributedIdApi.getNextId("U", "user");
// 输出: {"code": 0, "msg": "success", "data": "U2001"}
```

## 配置说明

### Leaf 配置项

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `infinite.id.enable` | 是否启用分布式 ID | `true` |
| `infinite.id.name` | 应用名称，用于标识不同的业务 | - |
| `infinite.id.coordinator.type` | 协调器类型：`zookeeper` 或 `etcd` | `zookeeper` |
| `infinite.id.snowflake.enable` | 是否启用 Snowflake 算法 | `true` |
| `infinite.id.segment.enable` | 是否启用 Segment 模式 | `false` |
| `infinite.id.jdbc.url` | 数据库连接 URL（Segment 模式必需） | - |
| `infinite.id.jdbc.username` | 数据库用户名（Segment 模式必需） | - |
| `infinite.id.jdbc.password` | 数据库密码（Segment 模式必需） | - |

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
| `infinite.etcd.retry.enabled` | 是否启用重试机制 | `true` |
| `infinite.etcd.retry.max-attempts` | 最大重试次数 | `3` |
| `infinite.etcd.retry.initial-backoff-ms` | 初始退避时间（毫秒） | `100` |
| `infinite.etcd.retry.max-backoff-ms` | 最大退避时间（毫秒） | `5000` |

## Segment 模式详解

Segment 模式是基于数据库的号段分配方案，参考美团 Leaf 的设计。相比 Snowflake 模式，Segment 模式具有以下特点：

### 优势

- ✅ 不依赖时钟，避免时钟回拨问题
- ✅ ID 趋势递增，对数据库索引友好
- ✅ 高性能，双 Buffer 预加载机制
- ✅ 可自定义步长，灵活控制 ID 增长速度
- ✅ 支持多业务隔离（不同 key）

### 劣势

- ❌ 依赖数据库，需要额外的数据库表
- ❌ ID 不是严格递增（多实例并发时）
- ❌ 需要定期维护数据库

### 工作原理

```
┌─────────────────────────────────────────────────────────────┐
│                    Segment 双 Buffer 机制                    │
│                                                             │
│  ┌──────────────────┐         ┌──────────────────┐        │
│  │   Buffer 0       │         │   Buffer 1       │        │
│  │  [1000-2000]     │◄───────►│  [2000-3000]     │        │
│  │  current: 1500   │  切换   │  current: 0      │        │
│  └──────────────────┘         └──────────────────┘        │
│           │                            ▲                    │
│           │ 使用到 90%                 │                    │
│           └────────────────────────────┘                    │
│                    触发异步加载下一个 Buffer                │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐  │
│  │              数据库 leaf_alloc 表                    │  │
│  │  biz_tag  │  max_id  │  step  │  update_time       │  │
│  │  order    │  3000    │  1000  │  2024-01-01        │  │
│  │  user     │  5000    │  1000  │  2024-01-01        │  │
│  └─────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

### 数据库表结构

创建 `leaf_alloc` 表：

```sql
CREATE TABLE `leaf_alloc` (
  `biz_tag` VARCHAR(128) NOT NULL COMMENT '业务标识',
  `max_id` BIGINT(20) NOT NULL DEFAULT 1 COMMENT '当前最大ID',
  `step` INT(11) NOT NULL COMMENT '步长',
  `description` VARCHAR(256) DEFAULT NULL COMMENT '业务描述',
  `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`biz_tag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Leaf号段分配表';
```

初始化业务数据：

```sql
-- 订单业务
INSERT INTO leaf_alloc (biz_tag, max_id, step, description) 
VALUES ('order', 1, 1000, '订单ID');

-- 用户业务
INSERT INTO leaf_alloc (biz_tag, max_id, step, description) 
VALUES ('user', 1, 1000, '用户ID');

-- 支付业务
INSERT INTO leaf_alloc (biz_tag, max_id, step, description) 
VALUES ('payment', 1, 2000, '支付ID');
```

### Segment 模式配置

#### 完整配置示例

```yaml
spring:
  application:
    name: order-service

infinite:
  id:
    enable: true
    name: order-service
    # 启用 Segment 模式
    segment:
      enable: true
    # 数据库配置
    jdbc:
      url: jdbc:mysql://localhost:3306/leaf?useUnicode=true&characterEncoding=utf8&useSSL=false
      username: root
      password: your_password

    # 可选：同时启用 Snowflake 模式
    snowflake:
      enable: false
    coordinator:
      type: etcd

  # 如果同时启用 Snowflake，需要配置协调器
  etcd:
    enable: false
```

#### 仅使用 Segment 模式

```yaml
infinite:
  id:
    enable: true
    name: order-service
    segment:
      enable: true
    jdbc:
      url: jdbc:mysql://localhost:3306/leaf
      username: root
      password: password
    # 关闭 Snowflake
    snowflake:
      enable: false
```

### Segment API 使用

#### 基础用法

```java
@Autowired
private DistributedIdApi distributedIdApi;

// 生成订单 ID
BaseResponse<String> orderId = distributedIdApi.getNextId("order");
System.out.println(orderId.getData()); // 输出: 1001

// 生成用户 ID
BaseResponse<String> userId = distributedIdApi.getNextId("user");
System.out.println(userId.getData()); // 输出: 1001
```

#### 批量生成

```java
// 批量生成 100 个订单 ID
BaseResponse<List<String>> orderIds = distributedIdApi.getNextId("order", 100);
// 输出: [1002, 1003, 1004, ..., 1101]
```

#### 带前缀生成

```java
// 生成带前缀的订单号
BaseResponse<String> orderNo = distributedIdApi.getNextId("ORD", "order");
System.out.println(orderNo.getData()); // 输出: ORD1102

// 批量生成带前缀的用户 ID
BaseResponse<List<String>> userIds = distributedIdApi.getNextId("U", "user", 10);
// 输出: [U1001, U1002, U1003, ..., U1010]
```

### 性能优化

#### 1. 调整步长（step）

根据业务 QPS 调整步长：

```sql
-- 高频业务（QPS > 1000）
UPDATE leaf_alloc SET step = 5000 WHERE biz_tag = 'order';

-- 低频业务（QPS < 100）
UPDATE leaf_alloc SET step = 500 WHERE biz_tag = 'user';
```

#### 2. 预加载阈值

当前 Segment 使用到 90% 时，会自动异步加载下一个 Segment，确保无缝切换。

#### 3. 并发控制

- 使用 ReadWriteLock 保证线程安全
- 使用 AtomicBoolean 防止重复加载
- 双 Buffer 机制避免阻塞

### 监控指标

建议监控以下指标：

```java
// 当前 Segment 剩余 ID 数量
long idle = segment.getIdle();

// Buffer 切换次数
int switchCount = buffer.getSwitchCount();

// 数据库更新频率
long updateFrequency = System.currentTimeMillis() - buffer.getUpdateTimestamp();
```

### Segment vs Snowflake 对比

| 特性 | Segment | Snowflake |
|------|---------|-----------|
| 依赖 | 数据库 | 协调器（ZooKeeper/etcd） |
| 性能 | 高（内存操作） | 高（内存操作） |
| ID 特点 | 趋势递增 | 趋势递增 + 时间戳 |
| 时钟回拨 | 不受影响 | 需要处理 |
| 扩展性 | 依赖数据库性能 | 依赖协调器性能 |
| 运维成本 | 需要维护数据库表 | 需要维护协调器集群 |
| 适用场景 | 对 ID 递增有要求的业务 | 需要全局唯一 + 时间信息 |

### 最佳实践

#### 1. 业务隔离

不同业务使用不同的 `biz_tag`：

```java
// 订单业务
distributedIdApi.getNextId("order");

// 用户业务
distributedIdApi.getNextId("user");

// 支付业务
distributedIdApi.getNextId("payment");
```

#### 2. 步长设置

根据业务 QPS 设置合理的步长：

- 低频业务（QPS < 100）：step = 500
- 中频业务（QPS 100-1000）：step = 1000
- 高频业务（QPS > 1000）：step = 5000

#### 3. 数据库连接池

使用连接池提升性能：

```yaml
infinite:
  id:
    jdbc:
      url: jdbc:mysql://localhost:3306/leaf?useUnicode=true&characterEncoding=utf8
      username: root
      password: password
      # 建议使用 HikariCP 或 Druid 连接池
```

#### 4. 定期清理

定期检查和清理不再使用的业务标识：

```sql
-- 查看所有业务标识
SELECT biz_tag, max_id, step, update_time FROM leaf_alloc;

-- 删除废弃的业务
DELETE FROM leaf_alloc WHERE biz_tag = 'deprecated_business';
```

### 故障处理

#### 数据库连接失败

```java
try {
    BaseResponse<String> id = distributedIdApi.getNextId("order");
} catch (ServerException e) {
    // 降级方案：使用本地 UUID 或时间戳
    String fallbackId = UUID.randomUUID().toString();
}
```

#### Segment 耗尽

如果 Segment 耗尽且下一个 Buffer 未准备好，会抛出 `SegmentOverflowException`：

```java
try {
    BaseResponse<String> id = distributedIdApi.getNextId("order");
} catch (SegmentOverflowException e) {
    // 重试或降级
    Thread.sleep(100);
    id = distributedIdApi.getNextId("order");
}
```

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
2. 修改配置文件 `infinite.id.coordinator.type=etcd`
3. 配置 etcd 连接信息
4. 重启应用

### 从 etcd 切换到 ZooKeeper

1. 添加 ZooKeeper 依赖
2. 修改配置文件 `infinite.id.coordinator.type=zookeeper` 或删除该配置（默认为 ZooKeeper）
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
@ConditionalOnProperty(value = "infinite.id.coordinator.type", havingValue = "consul")
public class ConsulCoordinatorAdapter implements CoordinatorApi {
    // 实现接口方法
}
```

## 常见问题

### Snowflake 模式

#### Q: 如何选择协调器？

- **ZooKeeper**：适合已有 ZooKeeper 集群的环境，功能成熟稳定
- **etcd**：适合云原生环境，性能更优，运维更简单

#### Q: 协调器挂了怎么办？

- Worker ID 已缓存到本地文件，应用重启后可继续使用
- 协调器恢复后，应用会自动重新连接

#### Q: 可以同时使用多个协调器吗？

- 不可以，每个应用实例只能选择一种协调器
- 但不同应用可以选择不同的协调器

### Segment 模式

#### Q: Segment 和 Snowflake 可以同时使用吗？

- 可以，两种模式可以同时启用
- 通过不同的业务 key 区分使用场景

#### Q: 数据库挂了怎么办？

- 当前 Buffer 中的 ID 仍可继续使用
- 建议配置数据库主从或集群保证高可用
- 可以实现降级方案（如使用 UUID）

#### Q: 如何保证 ID 的连续性？

- Segment 模式不保证严格连续
- 多实例并发时，ID 是趋势递增的
- 如需严格连续，建议单实例部署

#### Q: step 设置多大合适？

- 根据业务 QPS 设置：step = QPS × 预加载时间（秒）
- 例如：QPS 1000，预加载 10 秒，step = 10000
- 建议最小 500，最大 10000

#### Q: 如何迁移已有业务？

```sql
-- 设置起始 ID 为当前最大 ID + 1
UPDATE leaf_alloc 
SET max_id = (SELECT MAX(id) FROM your_business_table) + 1 
WHERE biz_tag = 'your_business';
```

## 参考文档

- [etcd 集成指南](./docs/etcd-integration-guide.md)
