# Infinite Spring Boot Starter Msg

[![Maven Central](https://img.shields.io/maven-central/v/io.adana/infinite-spring-boot-starter-msg.svg)](https://search.maven.org/artifact/io.adana/infinite-spring-boot-starter-msg)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](https://www.apache.org/licenses/LICENSE-2.0.html)

基于 RocketMQ 的分布式消息组件，提供注解驱动的消息生产与消费能力，支持多种消息模式、环境隔离、自定义重试等企业级特性。

## 特性

- [x] **注解驱动**: 使用声明式注解简化消息生产与消费
- [x] **多种消息模式**: 支持同步、异步、单向、批量、延迟、顺序、事务消息
- [x] **环境隔离**: 自动添加环境后缀，实现多环境消息隔离
- [x] **自定义重试**: 支持应用层自定义重试机制
- [x] **条件过滤**: 支持 SpEL 表达式进行消息过滤
- [x] **异常策略**: 灵活的异常处理策略（抛出、忽略、记录日志）
- [x] **消息模型**: 统一的消息基类，内置 traceId、重试次数等字段
- [x] **完全兼容**: 支持传统的继承方式和新注解方式

## 目录

- [快速开始](#快速开始)
- [依赖引入](#依赖引入)
- [配置说明](#配置说明)
- [消息消费](#消息消费)
- [消息生产](#消息生产)
- [环境隔离](#环境隔离)
- [高级特性](#高级特性)
- [最佳实践](#最佳实践)

---

## 快速开始

### 1. 引入依赖

```xml

<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-msg</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

### 2. 配置 RocketMQ

```yaml
rocketmq:
  name-server: localhost:9876
  producer:
    group: my-producer-group
```

### 3. 创建消息类

```java

@Data
public class UserMessage extends BaseMQMessage {
    private Long userId;
    private String username;
    private String email;
}
```

### 4. 发送消息

```java

@Service
public class UserService {

    @RocketMQProducer(topic = "user-topic", tag = "user-created")
    public void createUser(User user) {
        // 业务逻辑...
        // 方法执行完成后自动发送消息
    }
}
```

### 5. 消费消息

```java

@Component
@RocketMQConsumer(topic = "user-topic", consumerGroup = "user-consumer-group")
public class UserConsumer {

    @RocketMQMessageHandler
    public void handleUserCreated(UserMessage message) {
        System.out.println("收到用户创建消息: " + message);
    }
}
```

---

## 依赖引入

### Maven

```xml

<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-msg</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

### Gradle

```gradle
implementation 'io.adana:infinite-spring-boot-starter-msg:1.0-SNAPSHOT'
```

---

## 配置说明

### 基础配置

```yaml
rocketmq:
  name-server: localhost:9876  # RocketMQ NameServer 地址

  producer:
    group: my-producer-group   # 生产者组名
    send-message-timeout: 3000 # 发送超时时间（毫秒）
    retry-times-when-send-failed: 2  # 发送失败重试次数
```

### 环境隔离配置（可选）

```yaml
rocketmq:
  enhance:
    enabled-isolation: true  # 启用环境隔离
    # environment: dev  # 可选，不配置则自动从 spring.profiles.active 获取
```

**环境隔离效果**:

- 原始 topic: `user-topic` → 实际 topic: `user-topic_dev`
- 原始 consumerGroup: `user-group` → 实际 consumerGroup: `user-group_dev`

详细说明请参考 [环境隔离](#环境隔离) 章节。

---

## 消息消费

### @RocketMQConsumer

标记类作为 RocketMQ 消息消费者。

#### 注解参数

| 参数                  | 类型           | 默认值             | 说明                                |
|---------------------|--------------|-----------------|-----------------------------------|
| `topic`             | String       | `default_topic` | Topic 名称，支持环境隔离                   |
| `tag`               | String       | `*`             | Tag 名称，支持 `                       ||` 分隔多个 tag |
| `messageType`       | String       | `JSON`          | 消息类型：`TEXT`、`JSON`、`BINARY`       |
| `consumerGroup`     | String       | **必填**          | 消费者组名称，支持环境隔离                     |
| `messageModel`      | MessageModel | `CLUSTERING`    | 消息模型：`CLUSTERING`、`BROADCASTING`  |
| `consumeThreadMin`  | int          | `20`            | 消费线程最小数                           |
| `consumeThreadMax`  | int          | `64`            | 消费线程最大数                           |
| `maxReconsumeTimes` | int          | `-1`            | 最大重试次数（-1 表示使用 RocketMQ 默认值 16 次） |
| `enableCustomRetry` | boolean      | `false`         | 是否启用自定义重试                         |
| `maxRetryTimes`     | int          | `5`             | 自定义重试最大次数                         |
| `retryDelaySeconds` | int          | `5`             | 自定义重试延迟时间（秒）                      |

#### 基本用法

```java

@Component
@RocketMQConsumer(
        topic = "user-topic",
        tag = "user-created",
        consumerGroup = "user-consumer-group"
)
public class UserConsumer {

    @RocketMQMessageHandler
    public void handleUser(UserMessage message) {
        System.out.println("处理用户消息: " + message);
    }
}
```

#### 多订阅示例

订阅多个 tag（使用 `||` 分隔）：

```java

@Component
@RocketMQConsumer(
        topic = "order-topic",
        tag = "order-created || order-paid || order-completed",
        consumerGroup = "order-consumer-group"
)
public class OrderConsumer {

    @RocketMQMessageHandler
    public void handleOrder(OrderMessage message) {
        // 处理所有订单相关消息
    }
}
```

#### 广播模式

```java

@Component
@RocketMQConsumer(
        topic = "notification-topic",
        consumerGroup = "notification-consumer-group",
        messageModel = MessageModel.BROADCASTING  // 广播模式
)
public class NotificationConsumer {

    @RocketMQMessageHandler
    public void handleNotification(NotificationMessage message) {
        // 所有消费者都会收到这条消息
    }
}
```

### @RocketMQMessageHandler

标记消息处理方法。

#### 注解参数

| 参数               | 类型      | 默认值     | 说明                 |
|------------------|---------|---------|--------------------|
| `condition`      | String  | `""`    | SpEL 条件表达式，满足条件才处理 |
| `throwException` | boolean | `true`  | 是否抛出异常触发重试         |
| `enableRetry`    | boolean | `false` | 是否启用自定义重试（覆盖类级别配置） |

#### 方法签名要求

```java
// ✅ 正确：参数继承自 BaseMQMessage
@RocketMQMessageHandler
public void handleMessage(UserMessage message) {
    // 处理逻辑
}

// ❌ 错误：参数不是 BaseMQMessage 的子类
@RocketMQMessageHandler
public void handleMessage(String message) {
    // 不会被识别为处理方法
}
```

#### 条件过滤示例

只处理金额大于 100 的订单：

```java

@Component
@RocketMQConsumer(topic = "order-topic", consumerGroup = "order-consumer-group")
public class OrderConsumer {

    @RocketMQMessageHandler(condition = "#message.amount > 100")
    public void handleLargeOrder(OrderMessage message) {
        System.out.println("处理大额订单: " + message);
    }
}
```

处理年龄大于等于 18 的用户：

```java

@RocketMQMessageHandler(condition = "#message.age >= 18")
public void handleAdultUser(UserMessage message) {
    // 只处理成年用户
}
```

集合操作示例：

```java
// 判断集合不为空
@RocketMQMessageHandler(condition = "!#message.items.isEmpty()")
public void handleOrderWithItems(OrderMessage message) {
    // 只处理有商品的订单
}

// 判断集合包含指定元素
@RocketMQMessageHandler(condition = "#message.tags.contains('VIP')")
public void handleVipUser(UserMessage message) {
    // 只处理 VIP 用户
}
```

---

## 消息生产

### @RocketMQProducer - 同步消息

同步发送消息，会等待发送结果。

#### 注解参数

| 参数                  | 类型                | 默认值     | 说明                            |
|---------------------|-------------------|---------|-------------------------------|
| `topic`             | String            | **必填**  | Topic 名称，支持 SpEL 表达式          |
| `tag`               | String            | `""`    | Tag 名称，支持 SpEL 表达式            |
| `timeout`           | long              | `3000`  | 发送超时时间（毫秒）                    |
| `returnResult`      | boolean           | `false` | 是否返回发送结果                      |
| `exceptionStrategy` | ExceptionStrategy | `THROW` | 异常处理策略：`THROW`、`IGNORE`、`LOG` |
| `condition`         | String            | `""`    | SpEL 条件表达式                    |

#### 基本用法

```java

@Service
public class UserService {

    @RocketMQProducer(topic = "user-topic", tag = "user-created")
    public void createUser(User user) {
        // 业务逻辑
        // 方法执行完成后自动发送同步消息
    }
}
```

#### 条件发送

只有订单金额大于 1000 时才发送消息：

```java

@RocketMQProducer(
        topic = "order-topic",
        tag = "order-created",
        condition = "#order.amount > 1000"
)
public void createOrder(Order order) {
    // 只有 order.getAmount() > 1000 时才会发送消息
}
```

#### 动态 Topic 和 Tag

使用 SpEL 表达式动态计算 topic 和 tag：

```java

@RocketMQProducer(
        topic = "#message.topic",  // 从消息对象获取
        tag = "#message.tag"
)
public void sendDynamicMessage(DynamicMessage message) {
    // topic 和 tag 从 message 对象获取
}
```

#### 返回发送结果

```java

@RocketMQProducer(
        topic = "user-topic",
        tag = "user-created",
        returnResult = true
)
public SendResult createUserWithResult(User user) {
    // 返回 SendResult 对象
}
```

### @RocketMQProducerAsync - 异步消息

异步发送消息，不阻塞主线程。

#### 注解参数

| 参数                  | 类型                | 默认值    | 说明            |
|---------------------|-------------------|--------|---------------|
| `topic`             | String            | **必填** | Topic 名称      |
| `tag`               | String            | `""`   | Tag 名称        |
| `callbackBean`      | String            | `""`   | 自定义回调 Bean 名称 |
| `exceptionStrategy` | ExceptionStrategy | `LOG`  | 异常处理策略        |
| `condition`         | String            | `""`   | SpEL 条件表达式    |

#### 基本用法

```java

@Service
public class UserService {

    @RocketMQProducerAsync(topic = "user-topic", tag = "user-updated")
    public void updateUserAsync(User user) {
        // 异步发送，立即返回
    }
}
```

#### 自定义回调

```java
// 1. 定义回调 Bean
@Component("loggingSendCallback")
public class LoggingSendCallback implements SendCallback {
    @Override
    public void onSuccess(SendResult sendResult) {
        log.info("消息发送成功: {}", sendResult);
    }

    @Override
    public void onException(Throwable e) {
        log.error("消息发送失败", e);
    }
}

// 2. 使用回调
@RocketMQProducerAsync(
        topic = "user-topic",
        tag = "user-created",
        callbackBean = "loggingSendCallback"
)
public void createUserWithCallback(User user) {
    // 使用自定义回调
}
```

### @RocketMQProducerBatch - 批量消息

批量发送多条消息，提高效率。

#### 注解参数

| 参数                  | 类型                | 默认值    | 说明              |
|---------------------|-------------------|--------|-----------------|
| `topic`             | String            | **必填** | Topic 名称        |
| `tag`               | String            | `""`   | Tag 名称          |
| `batchSize`         | int               | `0`    | 批量大小限制（0 表示不限制） |
| `callbackBean`      | String            | `""`   | 自定义回调 Bean 名称   |
| `exceptionStrategy` | ExceptionStrategy | `LOG`  | 异常处理策略          |
| `condition`         | String            | `""`   | SpEL 条件表达式      |

#### 基本用法

```java

@Service
public class NotificationService {

    @RocketMQProducerBatch(
            topic = "notification-topic",
            tag = "batch",
            batchSize = 100
    )
    public void sendBatchNotifications(List<NotificationMessage> messages) {
        // 批量发送，每批最多 100 条
    }
}
```

**注意事项**:

- 方法参数必须是 `List` 类型
- List 元素必须继承自 `BaseMQMessage`
- RocketMQ 限制单次批量发送总大小不超过 4MB

### @RocketMQProducerDelay - 延迟消息

在指定延迟时间后消费消息。

#### 注解参数

| 参数                  | 类型                | 默认值     | 说明         |
|---------------------|-------------------|---------|------------|
| `topic`             | String            | **必填**  | Topic 名称   |
| `tag`               | String            | `""`    | Tag 名称     |
| `delayLevel`        | int               | **必填**  | 延迟等级（1-18） |
| `timeout`           | long              | `3000`  | 发送超时时间（毫秒） |
| `returnResult`      | boolean           | `false` | 是否返回发送结果   |
| `exceptionStrategy` | ExceptionStrategy | `THROW` | 异常处理策略     |
| `condition`         | String            | `""`    | SpEL 条件表达式 |

#### 延迟等级说明

| 等级 | 延迟时间 | 等级 | 延迟时间  |
|----|------|----|-------|
| 1  | 1 秒  | 10 | 6 分钟  |
| 2  | 5 秒  | 11 | 7 分钟  |
| 3  | 10 秒 | 12 | 8 分钟  |
| 4  | 30 秒 | 13 | 9 分钟  |
| 5  | 1 分钟 | 14 | 10 分钟 |
| 6  | 2 分钟 | 15 | 20 分钟 |
| 7  | 3 分钟 | 16 | 30 分钟 |
| 8  | 4 分钟 | 17 | 1 小时  |
| 9  | 5 分钟 | 18 | 2 小时  |

#### 基本用法

```java

@Service
public class OrderService {

    @RocketMQProducerDelay(
            topic = "order-topic",
            tag = "order-expire",
            delayLevel = 14  // 10 分钟后
    )
    public void scheduleOrderExpire(OrderMessage message) {
        // 10 分钟后发送消息，用于订单超时处理
    }
}
```

**应用场景**:

- 订单超时自动取消
- 定时提醒通知
- 延迟任务调度

### @RocketMQProducerOneWay - 单向消息

单向发送，不关心发送结果，效率最高但不保证可靠。

#### 注解参数

| 参数                  | 类型                | 默认值    | 说明         |
|---------------------|-------------------|--------|------------|
| `topic`             | String            | **必填** | Topic 名称   |
| `tag`               | String            | `""`   | Tag 名称     |
| `exceptionStrategy` | ExceptionStrategy | `LOG`  | 异常处理策略     |
| `condition`         | String            | `""`   | SpEL 条件表达式 |

#### 基本用法

```java

@Service
public class LogService {

    @RocketMQProducerOneWay(topic = "log-topic", tag = "access-log")
    public void sendAccessLog(LogMessage log) {
        // 单向发送日志，不关心发送结果
    }
}
```

**适用场景**:

- 日志收集
- 统计数据上报
- 对可靠性要求不高的场景

### @RocketMQProducerOrderly - 顺序消息

保证相同 shardingKey 的消息按顺序消费。

#### 注解参数

| 参数                  | 类型                | 默认值     | 说明            |
|---------------------|-------------------|---------|---------------|
| `topic`             | String            | **必填**  | Topic 名称      |
| `tag`               | String            | `""`    | Tag 名称        |
| `shardingKey`       | String            | **必填**  | 分片键（SpEL 表达式） |
| `async`             | boolean           | `false` | 是否异步发送        |
| `callbackBean`      | String            | `""`    | 异步回调 Bean 名称  |
| `timeout`           | long              | `3000`  | 发送超时时间（毫秒）    |
| `returnResult`      | boolean           | `false` | 是否返回发送结果      |
| `exceptionStrategy` | ExceptionStrategy | `THROW` | 异常处理策略        |
| `condition`         | String            | `""`    | SpEL 条件表达式    |

#### 基本用法

```java

@Service
public class OrderService {

    @RocketMQProducerOrderly(
            topic = "order-topic",
            tag = "order-created",
            shardingKey = "#message.userId"  // 按用户 ID 分片
    )
    public void createOrder(OrderMessage message) {
        // 同一用户的消息会按顺序消费
    }
}
```

#### 异步顺序发送

```java

@RocketMQProducerOrderly(
        topic = "order-topic",
        tag = "order-updated",
        shardingKey = "#p0.orderId",
        async = true,
        callbackBean = "orderlyCallback"
)
public void updateOrderAsync(OrderMessage message) {
    // 异步顺序发送
}
```

**应用场景**:

- 订单状态变更（需要按订单 ID 顺序处理）
- 库存操作（同一商品的库存操作需要顺序执行）
- 金融交易（同一账户的交易需要按时间顺序处理）

### @RocketMQProducerTransaction - 事务消息

保证分布式事务的最终一致性。

#### 注解参数

| 参数                    | 类型     | 默认值    | 说明            |
|-----------------------|--------|--------|---------------|
| `topic`               | String | **必填** | Topic 名称      |
| `tag`                 | String | `""`   | Tag 名称        |
| `transactionExecutor` | String | **必填** | 事务执行器 Bean 名称 |
| `condition`           | String | `""`   | SpEL 条件表达式    |

#### 事务消息流程

```
1. 发送半消息（Half Message）到 RocketMQ
2. 执行本地事务（通过 transactionExecutor 指定的 Bean）
3. 提交或回滚消息（根据本地事务执行结果）
4. RocketMQ 回查事务状态（如未收到确认）
```

#### 基本用法

**1. 定义事务执行器**

```java

@Component("paymentTransactionExecutor")
public class PaymentTransactionExecutor implements TransactionSendResultCallback<PaymentMessage> {

    @Autowired
    private PaymentService paymentService;

    @Override
    public LocalTransactionState executeLocalTransaction(PaymentMessage message) {
        try {
            // 执行本地事务：更新支付状态
            paymentService.updatePaymentStatus(message);
            return LocalTransactionState.COMMIT_MESSAGE;
        } catch (Exception e) {
            log.error("本地事务执行失败", e);
            return LocalTransactionState.ROLLBACK_MESSAGE;
        }
    }

    @Override
    public LocalTransactionState checkLocalTransaction() {
        // 回查本地事务状态
        return paymentService.checkPaymentStatus()
                ? LocalTransactionState.COMMIT_MESSAGE
                : LocalTransactionState.ROLLBACK_MESSAGE;
    }
}
```

**2. 使用事务消息注解**

```java

@Service
public class PaymentService {

    @RocketMQProducerTransaction(
            topic = "payment-topic",
            tag = "payment-completed",
            transactionExecutor = "paymentTransactionExecutor"
    )
    public void completePayment(PaymentMessage message) {
        // 方法执行后发送事务消息
    }
}
```

---

## 环境隔离

环境隔离功能可以自动在 topic 和 consumerGroup 后添加环境后缀，实现多环境消息隔离。

### 配置方式

#### 方式 1：使用 spring.profiles.active（推荐）

```yaml
# application-dev.yml
spring:
  profiles:
    active: dev  # 开发环境

rocketmq:
  enhance:
    enabled-isolation: true  # 启用环境隔离
```

**效果**:

- 原始 topic: `user-topic` → 实际 topic: `user-topic_dev`
- 原始 consumerGroup: `user-group` → 实际 consumerGroup: `user-group_dev`

#### 方式 2：显式配置 environment（会覆盖 spring.profiles.active）

```yaml
spring:
  profiles:
    active: dev

rocketmq:
  enhance:
    enabled-isolation: true
    environment: test  # 使用 test 环境，而不是 dev
```

**效果**:

- 原始 topic: `user-topic` → 实际 topic: `user-topic_test`

#### 方式 3：完全自动（默认行为）

如果不配置 `environment`，系统会按以下优先级获取：

1. `rocketmq.enhance.environment`（配置文件）
2. `spring.profiles.active`（自动获取）
3. `spring.profiles.default`（兜底）
4. 默认值 `prod`（最后的兜底值）

```yaml
rocketmq:
  enhance:
    enabled-isolation: true
    # 不配置 environment，自动从 spring.profiles.active 获取
```

### 环境优先级

```
配置文件中的 environment > spring.profiles.active > spring.profiles.default > "prod"
```

### 完整配置示例

#### application.yml

```yaml
rocketmq:
  name-server: localhost:9876
  producer:
    group: my-producer-group
  enhance:
    enabled-isolation: true  # 启用环境隔离
    # environment: dev  # 可选，不配置则自动从 spring.profiles.active 获取

spring:
  profiles:
    active: dev  # 当前激活的 profile
```

#### 消费者示例

```java

@Component
@RocketMQConsumer(
        topic = "user-topic",  // 实际会变成: user-topic_dev
        consumerGroup = "user-group"  // 实际会变成: user-group_dev
)
public class UserConsumer {

    @RocketMQMessageHandler
    public void handleUser(UserMessage message) {
        // 处理消息
    }
}
```

#### 生产者示例

```java

@Service
public class UserService {

    @RocketMQProducer(topic = "user-topic")  // 实际会发送到: user-topic_dev
    public void createUser(User user) {
        // 发送消息
    }
}
```

### 禁用环境隔离

```yaml
rocketmq:
  enhance:
    enabled-isolation: false  # 禁用环境隔离（默认）
```

---

## 高级特性

### BaseMQMessage 消息基类

所有消息类必须继承自 `BaseMQMessage`：

```java

@Data
public abstract class BaseMQMessage {
    /**
     * 业务键，用于 RocketMQ 控制台查看消费情况
     */
    protected String key;

    /**
     * 发送消息来源，用于排查问题
     */
    protected String source = "";

    /**
     * 发送时间
     */
    protected LocalDateTime sendTime = LocalDateTime.now();

    /**
     * 跟踪 id，用于 slf4j 等日志记录跟踪 id，方便查询业务链
     */
    protected String traceId = TraceIdUtil.getTraceId();

    /**
     * 重试次数，用于判断重试次数，超过重试次数发送异常警告
     */
    protected Integer retryTimes = 0;
}
```

#### 自定义消息类示例

```java

@Data
public class UserMessage extends BaseMQMessage {
    private Long userId;
    private String username;
    private String email;
    private Integer age;
}
```

### 自定义重试机制

#### 启用自定义重试

```java

@Component
@RocketMQConsumer(
        topic = "order-topic",
        consumerGroup = "order-consumer-group",
        enableCustomRetry = true,  // 启用自定义重试
        maxRetryTimes = 3,         // 最多重试 3 次
        retryDelaySeconds = 5      // 每次重试前等待 5 秒
)
public class OrderConsumer {

    @RocketMQMessageHandler
    public void handleOrder(OrderMessage message) {
        // 处理失败时会自动重试，最多 3 次
        // 每次重试前等待 5 秒
    }
}
```

#### 自定义重试特点

- 可以在重试前添加自定义逻辑（如延迟重试）
- 可以修改消息内容后重试
- 重试次数超过阈值后可以进入 DLQ 或记录日志

### 异常处理策略

所有生产者注解都支持 `exceptionStrategy` 参数：

| 策略       | 说明                              |
|----------|---------------------------------|
| `THROW`  | 抛出异常，中断方法执行                     |
| `IGNORE` | 忽略异常，静默失败                       |
| `LOG`    | 记录 ERROR 级别日志，但不抛出异常（推荐用于异步/批量） |

#### 示例

```java
// 同步消息默认策略是 THROW
@RocketMQProducer(
        topic = "user-topic",
        exceptionStrategy = ExceptionStrategy.THROW  // 发送失败会抛出异常
)
public void createUser(User user) {
    // ...
}

// 异步消息推荐使用 LOG 策略
@RocketMQProducerAsync(
        topic = "user-topic",
        exceptionStrategy = ExceptionStrategy.LOG  // 发送失败只记录日志
)
public void updateUserAsync(User user) {
    // ...
}
```

### SpEL 表达式支持

#### 生产者 SpEL

```java
// 从参数对象获取
@RocketMQProducer(topic = "#message.topic")
public void sendDynamic(DynamicMessage message) {
    // ...
}

// 从配置获取
@RocketMQProducer(topic = "@environment.getProperty('mq.topic')")
public void sendFromConfig(UserMessage message) {
    // ...
}

// 条件表达式
@RocketMQProducer(
        topic = "order-topic",
        condition = "#order.amount > 1000 and #order.status == 'PAID'"
)
public void sendOrder(Order order) {
    // 只有订单金额大于 1000 且状态为已支付时才发送
}
```

#### 消费者 SpEL

```java
// 属性访问
@RocketMQMessageHandler(condition = "#message.age >= 18")
public void handleAdult(UserMessage message) {
    // 只处理成年用户
}

// 嵌套对象
@RocketMQMessageHandler(condition = "#message.user.vip == true")
public void handleVipUser(OrderMessage message) {
    // 只处理 VIP 用户
}

// 集合操作
@RocketMQMessageHandler(condition = "#message.tags.contains('IMPORTANT')")
public void handleImportant(NotificationMessage message) {
    // 只处理包含 IMPORTANT 标签的消息
}

// 复杂表达式
@RocketMQMessageHandler(condition = "#message.amount > 1000 && #message.priority == 'HIGH'")
public void handleHighPriorityOrder(OrderMessage message) {
    // 只处理金额大于 1000 且优先级为高的订单
}
```

---

## 最佳实践

### 1. Topic 命名规范

```
{业务模块}-{功能}-{动作}
```

示例：

- `user-account-created` - 用户账户创建
- `order-payment-completed` - 订单支付完成
- `notification-email-sent` - 邮件通知发送

### 2. Consumer Group 命名规范

```
{应用名}-{模块名}-consumer-group
```

示例：

- `admin-user-consumer-group` - 管理后台用户消费者组
- `portal-order-consumer-group` - 门户订单消费者组

### 3. 消息类设计

```java

@Data
public class OrderMessage extends BaseMQMessage {
    // 使用有意义的业务键
    private String orderId;

    // 添加必要的业务字段
    private Long userId;
    private BigDecimal amount;
    private String status;

    // 避免添加大对象（如附件、图片等）
    // 可以只存储 ID，消费时再查询
}
```

### 4. 异常处理

```java

@Component
@RocketMQConsumer(topic = "order-topic", consumerGroup = "order-consumer-group")
public class OrderConsumer {

    // 对可重试的异常使用默认策略
    @RocketMQMessageHandler(throwException = true)
    public void handleRetryableOrder(OrderMessage message) {
        // 抛出异常会触发 RocketMQ 重试
    }

    // 对不可重试的异常使用 false
    @RocketMQMessageHandler(throwException = false)
    public void handleNonRetryableOrder(OrderMessage message) {
        try {
            // 业务逻辑
        } catch (Exception e) {
            // 记录日志但不抛出异常
            log.error("处理订单失败，消息: {}", message, e);
        }
    }
}
```

### 5. 消费幂等性

```java

@Component
@RocketMQConsumer(topic = "order-topic", consumerGroup = "order-consumer-group")
public class OrderConsumer {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @RocketMQMessageHandler
    public void handleOrder(OrderMessage message) {
        String key = "order:processed:" + message.getOrderId();

        // 使用 Redis 实现幂等性
        Boolean success = redisTemplate.opsForValue()
                .setIfAbsent(key, "1", Duration.ofHours(24));

        if (Boolean.TRUE.equals(success)) {
            // 第一次处理，执行业务逻辑
            processOrder(message);
        } else {
            log.info("订单已处理，跳过: {}", message.getOrderId());
        }
    }

    private void processOrder(OrderMessage message) {
        // 业务逻辑
    }
}
```

### 6. 监控与告警

```java

@Component
@RocketMQConsumer(
        topic = "order-topic",
        consumerGroup = "order-consumer-group",
        enableCustomRetry = true,
        maxRetryTimes = 3
)
public class OrderConsumer {

    @Autowired
    private MetricsService metricsService;

    @RocketMQMessageHandler
    public void handleOrder(OrderMessage message) {
        try {
            // 业务逻辑
            processOrder(message);

            // 成功指标
            metricsService.increment("order.consume.success");
        } catch (Exception e) {
            // 失败指标
            metricsService.increment("order.consume.failed");

            // 重试次数告警
            if (message.getRetryTimes() >= 3) {
                metricsService.increment("order.consume.maxRetry");
                // 发送告警通知
            }

            throw e;  // 触发重试
        }
    }
}
```

### 7. 多环境部署建议

#### 开发环境 (application-dev.yml)

```yaml
spring:
  profiles:
    active: dev

rocketmq:
  name-server: dev-rocketmq.example.com:9876
  producer:
    group: dev-producer-group
  enhance:
    enabled-isolation: true
```

#### 测试环境 (application-test.yml)

```yaml
spring:
  profiles:
    active: test

rocketmq:
  name-server: test-rocketmq.example.com:9876
  producer:
    group: test-producer-group
  enhance:
    enabled-isolation: true
```

#### 生产环境 (application-prod.yml)

```yaml
spring:
  profiles:
    active: prod

rocketmq:
  name-server: prod-rocketmq.example.com:9876
  producer:
    group: prod-producer-group
  enhance:
    enabled-isolation: true
```

---

## 迁移指南

### 从传统方式迁移到注解方式

#### 旧方式：继承基类

```java

@Component
public class LegacyConsumer extends RocketMQMessageListener<UserMessage> {
    @Override
    public void handleMessage(UserMessage message) {
        // 处理逻辑
    }
}
```

#### 新方式：使用注解

```java

@Component
@RocketMQConsumer(topic = "user-topic", consumerGroup = "user-consumer-group")
public class AnnotationConsumer {
    @RocketMQMessageHandler
    public void handle(UserMessage message) {
        // 处理逻辑
    }
}
```

**迁移优势**:

- 不需要继承基类，类结构更灵活
- 支持多个处理方法（通过条件过滤）
- 配置更集中，代码更简洁

---

## 技术支持

-
文档: [GitHub Wiki](https://github.com/stanley760/infinite/infinite-framework/infinite-spring-boot-starter-msg/README.md)
- 问题反馈: [GitHub Issues](https://github.com/stanley760/infinite/issues)
- 邮箱: merin@outlook.com

## License

[Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0.html)
