# Infinite Spring Boot Starter Msg

基于 `rocketmq-spring-boot-starter` 的 RocketMQ 增强 starter。当前实现只保留一套发送入口：JavaConfig 使用 `RocketMQOperations`，注解使用 `@RocketMQSend`，两者最终都会构造 `RocketMQSendRequest` 并走同一条发送链路。
## 核心特性

- ✅ **统一发送链路**：JavaConfig 和注解方式最终都走同一条发送链路
- ✅ **多种发送模式**：支持同步、异步、单向、顺序、延迟、批量、事务消息
- ✅ **注解驱动**：通过 `@RocketMQSend` 简化生产端发送，兼容保留 `@RocketMQConsumer`
- ✅ **环境隔离**：自动为 topic 和 consumerGroup 添加环境后缀
- ✅ **链路追踪**：自动注入 traceId，与 SkyWalking 集成
- ✅ **条件过滤**：支持 SpEL 表达式进行消息过滤
- ✅ **事务支持**：完整的 RocketMQ 事务消息支持
- ✅ **异常策略**：灵活的异常处理策略（抛出/记录日志/忽略）
- ✅ **发送时机**：支持方法返回后或事务提交后发送

## 快速开始

### 1. 添加依赖
```xml 
<dependency> 
    <groupId>io.adana.infinite.framework</groupId> 
    <artifactId>infinite-spring-boot-starter-msg</artifactId> 
</dependency>
```
### 2. 基础配置

```yaml
rocketmq:
  enabled: true
  name-server: 127.0.0.1:9876
  producer:
    group: order-service-producer

  enhance:
    enabled-isolation: true
    environment: dev
    annotation-enabled: true
    consumer:
      enabled: false
```

启用环境隔离后，生产和消费使用同一个 `RocketMQDestinationResolver`，topic 和 consumerGroup 会统一追加环境后缀。未显式配置 `environment` 时优先读取 `spring.profiles.active`，仍为空时使用 `prod`；如果名称已经带有当前环境后缀，不会重复追加。
```yaml
# 配置
rocketmq: 
  enhance: 
    enabled-isolation: true 
    environment: dev
#实际效果
topic: "order-topic" -> "order-topic_dev" 
consumerGroup: "order-group" -> "order-group_dev"

```

## 开源项目 SOP

该 starter 按 Spring Boot Starter 的官方风格组织：

- 自动装配在 `RocketMQTemplate` 存在且 `rocketmq.enabled=true` 时生效。
- 默认组件均使用 `@ConditionalOnMissingBean`，业务系统可覆盖 `RocketMQOperations`、`RocketMQDestinationResolver`、`RocketMQMessageConverter` 等 Bean。
- JavaConfig 和注解发送统一构造 `RocketMQSendRequest`，最终委托 `RocketMQTemplate`，不重复实现官方 starter 已提供的发送能力。
- 消费端新项目优先使用官方 `@RocketMQMessageListener`；自定义 `@RocketMQConsumer` 仅作为多 handler 条件分发的兼容能力，默认关闭。
- RocketMQ 消费失败重试和 DLQ 由 Broker 原生机制承接，starter 只透出 `maxReconsumeTimes`、handler 是否抛异常等必要控制点。
- 消息体建议提供稳定业务 key，便于顺序消息、幂等处理和控制台排查。

## JavaConfig 发送

```java
@Service
public class OrderEventPublisher {
    private final RocketMQOperations rocketMQOperations;

    public OrderEventPublisher(RocketMQOperations rocketMQOperations) {
        this.rocketMQOperations = rocketMQOperations;
    }

    public SendResult publish(OrderCreatedMessage message) {
        return (SendResult) rocketMQOperations.send(RocketMQSendRequest.builder()
                .mode(SendMode.ORDERLY)
                .topic("order-event")
                .tag("created")
                .key(message.getOrderId())
                .shardingKey(message.getOrderId())
                .payload(message)
                .timeout(Duration.ofSeconds(3))
                .build());
    }
}
```

## 注解发送

```java
@Service
public class OrderService {

    @RocketMQSend(
            mode = SendMode.ORDERLY,
            topic = "order-event",
            tag = "status-changed",
            payload = "#message",
            key = "#message.orderId",
            shardingKey = "#message.orderId",
            condition = "#message.status != null",
            timing = SendTiming.AFTER_COMMIT,
            exceptionPolicy = ExceptionPolicy.THROW
    )
    public void changeStatus(OrderStatusChangedMessage message) {
        // business logic
    }
}
```

支持模式：`SYNC`、`ASYNC`、`ONEWAY`、`ORDERLY`、`ORDERLY_ASYNC`、`DELAY`、`BATCH`、`TRANSACTION`。

## 事务消息

事务消息使用 RocketMQ 原生事务模型：发送半消息后由 `RocketMQLocalTransactionExecutor` 执行本地事务，并在 broker 回查时检查事务状态。

```java
@Component
public class PaymentTransactionExecutor implements RocketMQLocalTransactionExecutor {
    @Override
    public LocalTransactionState execute(Message message, Object arg) {
        return LocalTransactionState.COMMIT_MESSAGE;
    }

    @Override
    public LocalTransactionState check(MessageExt message) {
        return LocalTransactionState.COMMIT_MESSAGE;
    }
}
```

只有一个 executor 时会自动使用；存在多个 executor 时，事务发送的 `transactionArg` 必须传入具体 executor。

## 消息体设计

### 推荐：继承 BaseMQMessage

框架提供了基础消息类，自动处理 traceId、key 等字段：

```java
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderCreatedMessage extends BaseMQMessage {
    
    private String orderId;
    private String userId;
    private BigDecimal amount;
    private LocalDateTime createTime;
    
    public OrderCreatedMessage(String orderId, String userId, BigDecimal amount) {
        this.setSource("order-service");  // 设置来源
        this.setKey(orderId);              // 设置业务键
        this.orderId = orderId;
        this.userId = userId;
        this.amount = amount;
        this.createTime = LocalDateTime.now();
    }
}
```

**BaseMQMessage 包含的字段：**
- `key` - 业务键，用于 RocketMQ 控制台查询
- `source` - 消息来源，便于问题排查
- `sendTime` - 发送时间（自动设置）
- `traceId` - 链路追踪ID（自动从 SkyWalking 或 MDC 获取）
- `retryTimes` - 重试次数

### 自定义消息体

也可以不使用继承，直接定义普通类：

```java
@Data
public class PaymentMessage {
    private String paymentNo;
    private String orderId;
    private BigDecimal amount;
    private String payMethod;
    private String status;
}
```

**注意**：如果不继承 `BaseMQMessage`，需要在发送时显式指定 key：

```java
@RocketMQSend(
    topic = "payment-topic",
    key = "#message.paymentNo"  // 显式指定 key
)
public void processPayment(PaymentMessage message) {
    // ...
}
```

## 完整示例代码

项目中提供了完整的示例代码，位于 `src/test/java/io/adana/infinite/framework/msg/rocketmq/example` 目录：

### 消息体示例
- [OrderCreatedMessage](src/test/java/io/adana/infinite/framework/msg/rocketmq/example/message/OrderCreatedMessage.java) - 继承 BaseMQMessage 的订单创建消息
- [OrderStatusChangedMessage](src/test/java/io/adana/infinite/framework/msg/rocketmq/example/message/OrderStatusChangedMessage.java) - 订单状态变更消息
- [PaymentMessage](src/test/java/io/adana/infinite/framework/msg/rocketmq/example/message/PaymentMessage.java) - 不继承 BaseMQMessage 的支付消息
- [LogMessage](src/test/java/io/adana/infinite/framework/msg/rocketmq/example/message/LogMessage.java) - 日志消息

### 生产者示例
- [OrderEventPublisher](src/test/java/io/adana/infinite/framework/msg/rocketmq/example/producer/OrderEventPublisher.java) - JavaConfig 方式发送消息
- [OrderService](src/test/java/io/adana/infinite/framework/msg/rocketmq/example/producer/OrderService.java) - 注解方式发送消息（13个不同场景）
- [OrderTransactionExecutor](src/test/java/io/adana/infinite/framework/msg/rocketmq/example/producer/OrderTransactionExecutor.java) - 事务消息执行器

### 消费者示例
- [OrderEventConsumer](src/test/java/io/adana/infinite/framework/msg/rocketmq/example/consumer/OrderEventConsumer.java) - 基础并发消费
- [OrderFilterConsumer](src/test/java/io/adana/infinite/framework/msg/rocketmq/example/consumer/OrderFilterConsumer.java) - 条件过滤消费
- [OrderOrderlyConsumer](src/test/java/io/adana/infinite/framework/msg/rocketmq/example/consumer/OrderOrderlyConsumer.java) - 顺序消费
- [ConfigBroadcastConsumer](src/test/java/io/adana/infinite/framework/msg/rocketmq/example/consumer/ConfigBroadcastConsumer.java) - 广播模式消费
- [OrderExceptionConsumer](src/test/java/io/adana/infinite/framework/msg/rocketmq/example/consumer/OrderExceptionConsumer.java) - 异常处理策略
- [OrderCancelConsumer](src/test/java/io/adana/infinite/framework/msg/rocketmq/example/consumer/OrderCancelConsumer.java) - 延迟消息消费

## 注解消费

新项目建议优先使用 RocketMQ 官方 `@RocketMQMessageListener`，避免重复实现监听容器、消费重试和 DLQ 语义：

```java
@Component
@RocketMQMessageListener(
        topic = "order-event_dev",
        consumerGroup = "order-service_dev",
        selectorExpression = "created || status-changed"
)
public class OrderEventListener implements RocketMQListener<OrderCreatedMessage> {

    @Override
    public void onMessage(OrderCreatedMessage message) {
        // consume message
    }
}
```

`@RocketMQConsumer` 是兼容旧项目的轻量封装，默认关闭。只有需要框架内置的多 handler 条件分发时，再显式开启：

```yaml
rocketmq:
  enhance:
    consumer:
      enabled: true
```

```java
@RocketMQConsumer(
        topic = "order-event",
        tag = "created || status-changed",
        consumerGroup = "order-service",
        orderly = true
)
public class OrderEventConsumer {

    @RocketMQMessageHandler(condition = "#message.orderId != null")
    public void handle(OrderCreatedMessage message) {
        // consume message
    }
}
```

消费端由 `DefaultRocketMQConsumerRegistry` 扫描 `@RocketMQConsumer`，启动 `DefaultMQPushConsumer`，支持集群/广播模式、并发/顺序消费、Tag 订阅、多 handler 条件匹配。

## Kafka 增强支持

Kafka 实现贴合 Kafka 自身模型，不提供 RocketMQ 的 Tag、延迟级别、半消息事务等语义。当前能力包括统一发送入口、注解发送、注解消费、环境隔离、traceId header 透传、基于 record key 的分区顺序、手动 ack 消费确认。

### Kafka 基础配置

```yaml
kafka:
  enabled: true
  bootstrap-servers: 127.0.0.1:9092
  enhance:
    enabled-isolation: true
    environment: dev
    annotation-enabled: true
    consumer:
      enabled: false
      concurrency: 3
    retry:
      enabled: true
      max-attempts: 3
      initial-interval: 1000
      multiplier: 2.0
      max-interval: 10000
    dlt:
      enabled: true
      suffix: .DLT
      same-partition: true

spring:
  kafka:
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
      properties:
        acks: all
        enable.idempotence: true
    consumer:
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.springframework.kafka.support.serializer.JsonDeserializer
      properties:
        spring.json.trusted.packages: "*"
      enable-auto-commit: false
```

启用环境隔离后，topic 和 consumerGroup 会统一追加环境后缀：

```text
topic: "order-event" -> "order-event_dev"
consumerGroup: "order-service" -> "order-service_dev"
```

### Kafka 消费建议

Kafka 消费默认推荐使用 Spring Kafka 官方 `@KafkaListener`，starter 不重复实现监听容器、错误处理和重试语义：

```java
@Component
public class OrderEventListener {

    @KafkaListener(topics = "order-event_dev", groupId = "order-service_dev")
    public void onMessage(OrderCreatedMessage message) {
        // consume message
    }
}
```

开启 `kafka.enhance.retry.enabled=true` 后，starter 会在没有业务自定义 `CommonErrorHandler` 时自动注册 Spring Kafka 官方 `DefaultErrorHandler`。同时开启 `kafka.enhance.dlt.enabled=true` 后，重试耗尽的消息会通过 `DeadLetterPublishingRecoverer` 发布到原 topic 加后缀的 DLT，例如 `order-event_dev.DLT`。

如需完全自定义重试、异常分类、DLT 路由或 `@RetryableTopic`，声明自己的 `CommonErrorHandler` 即可覆盖 starter 默认实现。

### Kafka JavaConfig 发送

```java
@Service
public class OrderEventPublisher {
    private final KafkaOperations kafkaOperations;

    public OrderEventPublisher(KafkaOperations kafkaOperations) {
        this.kafkaOperations = kafkaOperations;
    }

    public Object publish(OrderCreatedMessage message) {
        return kafkaOperations.send(KafkaSendRequest.builder()
                .mode(KafkaSendMode.SYNC)
                .topic("order-event")
                .key(message.getOrderId())
                .payload(message)
                .timeout(Duration.ofSeconds(3))
                .build());
    }
}
```

同一个 key 的消息会进入同一个 partition，Kafka 只保证单 partition 内有序。

### Kafka 注解发送

```java
@Service
public class OrderService {

    @KafkaSend(
            mode = KafkaSendMode.ASYNC,
            topic = "order-event",
            key = "#message.orderId",
            payload = "#message",
            condition = "#message.status != null",
            timing = KafkaSendTiming.AFTER_COMMIT,
            exceptionPolicy = KafkaExceptionPolicy.THROW
    )
    public void changeStatus(OrderStatusChangedMessage message) {
        // business logic
    }
}
```

支持模式：`SYNC`、`ASYNC`、`ONEWAY`、`BATCH`。

### Kafka 注解消费

`@KafkaConsumer` 是兼容旧项目的轻量封装，默认关闭。新项目建议优先使用 Spring Kafka 官方 `@KafkaListener`；只有确实需要框架内置的多 handler 条件分发时，再显式开启：

```yaml
kafka:
  enhance:
    consumer:
      enabled: true
```

```java
@KafkaConsumer(
        topics = {"order-event"},
        consumerGroup = "order-service",
        concurrency = 3
)
public class OrderEventConsumer {

    @KafkaMessageHandler(condition = "#message.orderId != null")
    public void handle(OrderCreatedMessage message) {
        // consume message
    }
}
```

消费端由 `DefaultKafkaConsumerRegistry` 扫描 `@KafkaConsumer`，启动 `ConcurrentMessageListenerContainer`。消费成功后手动提交 offset；handler 抛出异常时不提交 offset，由 Spring Kafka 容器错误处理策略决定重试、暂停或进入 DLT。
