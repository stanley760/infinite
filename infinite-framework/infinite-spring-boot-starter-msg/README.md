# Infinite Spring Boot Starter Msg

基于 `rocketmq-spring-boot-starter` 的 RocketMQ 增强 starter。当前实现只保留一套发送入口：JavaConfig 使用 `RocketMQOperations`，注解使用 `@RocketMQSend`，两者最终都会构造 `RocketMQSendRequest` 并走同一条发送链路。
## 核心特性

- ✅ **统一发送链路**：JavaConfig 和注解方式最终都走同一条发送链路
- ✅ **多种发送模式**：支持同步、异步、单向、顺序、延迟、批量、事务消息
- ✅ **注解驱动**：通过 `@RocketMQSend` / `@KafkaSend` 简化生产端发送，消费端使用官方监听注解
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
- 消费端统一使用官方 `@RocketMQMessageListener`，不重复实现监听容器、消费重试和 DLQ 语义。
- RocketMQ 消费失败重试和 DLQ 由 Broker 原生机制承接。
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

### 官方生产者重试

RocketMQ 的发送重试由官方客户端控制。`retryTimesWhenSendFailed` 控制同步发送失败重试次数，`retryTimesWhenSendAsyncFailed` 控制异步发送失败重试次数，`retryNextServer` 表示失败后是否切换到下一台 broker。

```yaml
rocketmq:
  name-server: 127.0.0.1:9876
  producer:
    group: order-service-producer
    send-message-timeout: 3000
    retry-times-when-send-failed: 2
    retry-times-when-send-async-failed: 2
    retry-next-server: true
```

```java
@Service
public class OrderEventPublisher {
    private final RocketMQOperations rocketMQOperations;

    public OrderEventPublisher(RocketMQOperations rocketMQOperations) {
        this.rocketMQOperations = rocketMQOperations;
    }

    public SendResult publish(OrderCreatedMessage message) {
        return (SendResult) rocketMQOperations.send(RocketMQSendRequest.builder()
                .mode(SendMode.SYNC)
                .topic("order-event")
                .tag("created")
                .key(message.getOrderId())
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

## RocketMQ 官方消费

使用 RocketMQ 官方 `@RocketMQMessageListener`：

### 基础并发消费

```java
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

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

### 顺序消费

顺序消费需要生产端使用稳定的 `shardingKey`，同一个 key 的消息才会进入同一个队列并保持顺序。

```java
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Component
@RocketMQMessageListener(
        topic = "order-event_dev",
        consumerGroup = "order-service-orderly_dev",
        selectorExpression = "created || status-changed",
        consumeMode = ConsumeMode.ORDERLY,
        consumeThreadNumber = 4,
        maxReconsumeTimes = 3
)
public class OrderEventOrderlyListener implements RocketMQListener<OrderCreatedMessage> {

    @Override
    public void onMessage(OrderCreatedMessage message) {
        // consume orderly message
    }
}
```

### 广播消费

广播模式下，同一个 consumer group 内每个实例都会收到一份消息，适合本地缓存刷新、配置同步等场景。

```java
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Component
@RocketMQMessageListener(
        topic = "config-event_dev",
        consumerGroup = "config-service-broadcast_dev",
        selectorExpression = "refresh",
        messageModel = MessageModel.BROADCASTING
)
public class ConfigRefreshListener implements RocketMQListener<ConfigRefreshMessage> {

    @Override
    public void onMessage(ConfigRefreshMessage message) {
        // refresh local cache
    }
}
```

### SQL92 过滤

需要 Broker 开启 SQL 过滤能力。普通 Tag 过滤继续使用默认 `selectorExpression` 即可。

```java
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.annotation.SelectorType;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Component
@RocketMQMessageListener(
        topic = "payment-event_dev",
        consumerGroup = "payment-service_dev",
        selectorType = SelectorType.SQL92,
        selectorExpression = "amount > 100 and status = 'SUCCESS'"
)
public class PaymentEventListener implements RocketMQListener<PaymentMessage> {

    @Override
    public void onMessage(PaymentMessage message) {
        // consume filtered message
    }
}
```

## Kafka 增强支持

Kafka 实现贴合 Kafka 自身模型，不提供 RocketMQ 的 Tag、延迟级别、半消息事务等语义。当前能力包括统一发送入口、注解发送、环境隔离、traceId header 透传、基于 record key 的分区顺序，以及基于官方 `CommonErrorHandler` 的重试和 DLT 配置。

### Kafka 基础配置

```yaml
kafka:
  enabled: true
  bootstrap-servers: 127.0.0.1:9092
  enhance:
    enabled-isolation: true
    environment: dev
    annotation-enabled: true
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

### Kafka 官方消费

消费端使用 Spring Kafka 官方 `@KafkaListener`，并发、ack、重试、DLT、反序列化和生命周期管理均交给 Spring Kafka 官方能力处理。

#### 基础消费

```java
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventListener {

    @KafkaListener(topics = "order-event_dev", groupId = "order-service_dev")
    public void onMessage(OrderCreatedMessage message) {
        // consume message
    }
}
```

#### 并发消费

```java
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventConcurrentListener {

    @KafkaListener(
            topics = "order-event_dev",
            groupId = "order-service_dev",
            concurrency = "3"
    )
    public void onMessage(OrderCreatedMessage message) {
        // consume message concurrently
    }
}
```

#### 读取 key、topic 和 header

```java
import io.adana.infinite.framework.common.domain.consts.TraceConstants;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class OrderEventHeaderListener {

    @KafkaListener(topics = "order-event_dev", groupId = "order-service_dev")
    public void onMessage(@Payload OrderCreatedMessage message,
                          @Header(KafkaHeaders.RECEIVED_KEY) String key,
                          @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
                          @Header(name = TraceConstants.TRACE_ID, required = false) String traceId) {
        // consume message with metadata
    }
}
```

#### 手动 ack (应对并发多线程中，offset更新了，但是消息消费失败的情况)

```yaml
spring:
  kafka:
    listener:
      ack-mode: manual
```

```java
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class OrderEventManualAckListener {

    @KafkaListener(topics = "order-event_dev", groupId = "order-service_dev")
    public void onMessage(OrderCreatedMessage message, Acknowledgment acknowledgment) {
        try {
            // 执行业务逻辑
            processOrder(message);

            // 成功后才提交 offset
            acknowledgment.acknowledge();

        } catch (Exception e) {
            // 不提交 offset,让 Spring Kafka 的 DefaultErrorHandler 处理重试
            // 重试耗尽后会自动发送到 DLT
            log.error("消息消费失败,将触发重试: {}", message.getOrderId(), e);
            throw e; // 抛出异常触发重试机制
        }
    }

    private void processOrder(OrderCreatedMessage message) {
        // 业务逻辑
    }
}
```

#### DLT 消费

开启 `kafka.enhance.dlt.enabled=true` 后，默认 DLT topic 为原 topic 加后缀，例如 `order-event_dev.DLT`。

```java
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventDltListener {

    @KafkaListener(topics = "order-event_dev.DLT", groupId = "order-service-dlt_dev")
    public void onDltMessage(OrderCreatedMessage message) {
        // persist or alert failed message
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

### 官方生产者重试

Kafka 的发送重试由官方 producer 控制，推荐直接通过 `spring.kafka.producer.properties` 开启幂等和重试，避免在业务层再包一层重发逻辑。

```yaml
spring:
  kafka:
    producer:
      acks: all
      properties:
        enable.idempotence: true
        retries: 3
        delivery.timeout.ms: 120000
        retry.backoff.ms: 1000
        max.in.flight.requests.per.connection: 5
```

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

