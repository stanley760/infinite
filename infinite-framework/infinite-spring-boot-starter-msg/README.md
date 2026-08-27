# Infinite Spring Boot Starter Msg

基于 `rocketmq-spring-boot-starter` 和 `spring-kafka` 的消息中间件增强 starter。提供统一发送入口：JavaConfig 使用 `RocketMQOperations`/`KafkaOperations`，注解使用 `@RocketMQSend`/`@KafkaSend`，两者最终都会构造对应的 SendRequest 并走同一条发送链路。

## 核心特性

### 通用特性
- ✅ **环境隔离**：自动为 topic 和 consumerGroup 添加环境后缀（如 `_dev`, `_test`）
- ✅ **链路追踪**：自动注入 traceId，与 SkyWalking 集成
- ✅ **注解驱动**：通过 `@RocketMQSend` / `@KafkaSend` 简化生产端发送
- ✅ **条件过滤**：支持 SpEL 表达式进行消息过滤
- ✅ **异常策略**：灵活的异常处理策略（抛出/记录日志/忽略）
- ✅ **发送时机**：支持方法返回后或事务提交后发送
- ✅ **性能监控**：内置发送耗时统计和日志

### RocketMQ 专属特性
- ✅ **多种发送模式**：同步、异步、单向、顺序、延迟、批量、事务消息
- ✅ **Tag 过滤**：服务端消息过滤，支持 Tag 和 SQL92
- ✅ **顺序消息**：基于 shardingKey 保证单队列内有序
- ✅ **延迟消息**：18个预定义延迟级别
- ✅ **事务消息**：基于半消息机制的分布式事务
- ✅ **消息轨迹**：原生支持消息全链路追踪

### Kafka 专属特性
- ✅ **分区策略**：基于 key 的 partition 路由
- ✅ **事务发送**：与 Spring 事务集成的 Kafka 事务
- ✅ **批量发送**：利用 Kafka 客户端自动 batching
- ✅ **消费者重试**：Spring Kafka DefaultErrorHandler + 指数退避
- ✅ **死信队列**：DLT Topic 自动管理（后缀可配置）
- ✅ **幂等性**：enable.idempotence 支持

---

## 快速开始

### 1. 添加依赖

```xml
<dependency>
    <groupId>io.adana.infinite.framework</groupId>
    <artifactId>infinite-spring-boot-starter-msg</artifactId>
</dependency>
```

### 2. 基础配置

#### RocketMQ 基础配置

```yaml
rocketmq:
  name-server: 127.0.0.1:9876
  producer:
    group: order-service-producer

infinite.rocketmq:
  enabled: true                # 框架增强总开关

infinite.rocketmq.enhance:
  enabled-isolation: true      # 启用环境隔离
  environment: dev             # 可选，不配置则从 spring.profiles.active 自动获取
  annotation-enabled: true     # 启用注解功能
```

#### Kafka 基础配置

```yaml
infinite.kafka:
  enabled: true

infinite.kafka.enhance:
  enabled-isolation: true      # 启用环境隔离
  environment: dev             # 可选，不配置则从 spring.profiles.active 自动获取
  annotation-enabled: true     # 启用注解功能

spring:
  kafka:
    bootstrap-servers: 127.0.0.1:9092
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
    consumer:
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.springframework.kafka.support.serializer.JsonDeserializer
      properties:
        spring.json.trusted.packages: "*"
```

---

## 通用特性详解

### 环境隔离（Environment Isolation）

当启用 `enabled-isolation=true` 后，系统会自动为 topic 和 consumerGroup 添加环境后缀。

#### 工作原理

```
用户配置: topic = "order-event"
环境: dev
实际订阅: "order-event_dev"
```

**优先级规则：**
1. 如果显式配置 `environment`，优先使用该值
2. 否则从 `spring.profiles.active` 自动获取
3. 如果都没有配置，默认使用 `prod`

**智能防重复：** 如果 topic 已经包含环境后缀，不会重复追加。

#### 配置示例

```yaml
# application-dev.yml
spring:
  profiles:
    active: dev

infinite.rocketmq:
  enhance:
    enabled-isolation: true
    # environment 不配置，自动使用 "dev"

infinite.kafka:
  enhance:
    enabled-isolation: true
    # environment 不配置，自动使用 "dev"
```

**效果：**
- RocketMQ topic: `order-event` → `order-event_dev`
- RocketMQ consumerGroup: `order-group` → `order-group_dev`
- Kafka topic: `payment-event` → `payment-event_dev`
- Kafka groupId: `payment-service` → `payment-service_dev`

---

## RocketMQ 专属章节

### RocketMQ 完整配置示例

```yaml
rocketmq:
  name-server: 127.0.0.1:9876
  producer:
    group: order-service-producer
    send-message-timeout: 3000
    retry-times-when-send-failed: 2
    retry-times-when-send-async-failed: 2
    retry-next-server: true

infinite.rocketmq:
  enabled: true

infinite.rocketmq.enhance:
  enabled-isolation: true
  environment: dev
  annotation-enabled: true
  default-timeout: 3000
  
  # 顺序消息配置
  orderly:
    retry-interval-ms: 1000
    suspend-max-time-ms: 60000
```

### RocketMQ 发送模式

框架支持 8 种发送模式（`SendMode`）：

| 模式 | 说明 | 适用场景 |
|------|------|----------|
| `SYNC` | 同步发送，等待确认 | 普通业务消息 |
| `ASYNC` | 异步发送，回调处理 | 高吞吐场景 |
| `ONEWAY` | 单向发送，不等待结果 | 日志收集 |
| `ORDERLY` | 顺序发送，保证有序 | 订单状态流转 |
| `ORDERLY_ASYNC` | 顺序异步发送 | 高吞吐顺序消息 |
| `DELAY` | 延迟消息（18个级别） | 订单超时取消 |
| `BATCH` | 批量发送（4MB限制） | 批量通知 |
| `TRANSACTION` | 事务消息（半消息） | 分布式事务 |

### JavaConfig 发送

```java
@Service
public class OrderEventPublisher {
    private final RocketMQOperations rocketMQOperations;

    public OrderEventPublisher(RocketMQOperations rocketMQOperations) {
        this.rocketMQOperations = rocketMQOperations;
    }

    /**
     * 同步发送顺序消息
     */
    public SendResult publish(OrderCreatedMessage message) {
        return (SendResult) rocketMQOperations.send(RocketMQSendRequest.builder()
                .mode(SendMode.ORDERLY)
                .topic("order-event")
                .tag("created")
                .key(message.getOrderId())
                .shardingKey(message.getOrderId())  // 保证相同 orderId 的消息有序
                .payload(message)
                .timeout(Duration.ofSeconds(3))
                .build());
    }
}
```

### 注解发送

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

**支持的发送时机（SendTiming）：**
- `AFTER_RETURNING`：方法返回后立即发送（默认）
- `AFTER_COMMIT`：事务提交后发送（仅在事务上下文中有效）

**异常处理策略（ExceptionPolicy）：**
- `THROW`：抛出异常（默认）
- `LOG`：记录日志并吞掉异常
- `IGNORE`：忽略异常，不做任何处理

### 事务消息

RocketMQ 事务消息基于**半消息机制**，需要实现 `RocketMQLocalTransactionExecutor` 接口。

#### 步骤 1：实现事务执行器

```java
@Component("orderTransactionExecutor")
@Slf4j
@RequiredArgsConstructor
public class OrderTransactionExecutor implements RocketMQLocalTransactionExecutor {

    private final OrderRepository orderRepository;

    /**
     * 执行本地事务（发送半消息后立即调用）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public LocalTransactionState execute(Message message, Object arg) {
        try {
            OrderMessage order = (OrderMessage) message.getPayload();
            
            // 1. 幂等性检查
            if (orderRepository.existsByOrderId(order.getOrderId())) {
                log.warn("订单已存在，跳过创建: {}", order.getOrderId());
                return LocalTransactionState.COMMIT_MESSAGE;
            }

            // 2. 保存订单
            orderRepository.save(order);
            
            log.info("订单本地事务执行成功: {}", order.getOrderId());
            return LocalTransactionState.COMMIT_MESSAGE;
            
        } catch (Exception e) {
            log.error("本地事务执行失败", e);
            return LocalTransactionState.ROLLBACK_MESSAGE;
        }
    }

    /**
     * Broker 回查事务状态（网络异常或应用重启时触发）
     */
    @Override
    public LocalTransactionState check(MessageExt message) {
        try {
            String orderId = message.getKeys();
            
            // 查询本地数据库，判断订单是否已创建
            boolean orderExists = orderRepository.existsByOrderId(orderId);

            if (orderExists) {
                log.info("事务状态检查成功: orderId={}", orderId);
                return LocalTransactionState.COMMIT_MESSAGE;
            } else {
                log.warn("事务状态未知: orderId={}", orderId);
                return LocalTransactionState.UNKNOW;  // 继续等待下次回查
            }
            
        } catch (Exception e) {
            log.error("事务状态检查失败", e);
            return LocalTransactionState.UNKNOW;
        }
    }
}
```

#### 步骤 2：使用事务执行器

**方式 A：单个 Executor 时自动识别**

```java
@Component
public class SingleExecutorService {
    
    @RocketMQSend(
        mode = SendMode.TRANSACTION,
        topic = "order-topic",
        tag = "created",
        payload = "#order",
        key = "#order.orderId"
        // transactionArg 不填，自动使用唯一的 Executor
    )
    @Transactional
    public void createOrder(OrderMessage order) {
        // 业务逻辑（可选，因为 executor 中已经处理了）
    }
}
```

**方式 B：多个 Executor 时显式指定**

```java
@Service
@RequiredArgsConstructor
public class MultiExecutorService {

    private final OrderRepository orderRepository;

    /**
     * 创建订单 - 使用订单事务执行器
     */
    @RocketMQSend(
        mode = SendMode.TRANSACTION,
        topic = "order-topic",
        tag = "created",
        payload = "#order",
        key = "#order.orderId",
        transactionArg = "@orderTransactionExecutor"  // ← 指定 Bean 名称
    )
    @Transactional
    public OrderMessage createOrder(OrderMessage order) {
        log.info("创建订单请求: {}", order.getOrderId());
        return order;
    }

    /**
     * 处理支付 - 使用支付事务执行器
     */
    @RocketMQSend(
        mode = SendMode.TRANSACTION,
        topic = "payment-topic",
        tag = "success",
        payload = "#payment",
        key = "#payment.paymentNo",
        transactionArg = "@paymentTransactionExecutor"  // ← 指定另一个 Executor
    )
    @Transactional
    public PaymentMessage processPayment(PaymentMessage payment) {
        log.info("处理支付请求: {}", payment.getPaymentNo());
        return payment;
    }
}
```

**重要说明：**
- 只有一个 `RocketMQLocalTransactionExecutor` 时，`transactionArg` 可不填
- 存在多个 Executor 时，必须通过 `transactionArg = "@beanName"` 指定具体使用哪个
- `execute()` 方法在发送半消息后立即调用
- `check()` 方法由 Broker 主动回查调用（网络异常或应用重启时）

### RocketMQ 消费监听

使用 RocketMQ 官方 `@RocketMQMessageListener` 注解。

#### 基础并发消费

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
        log.info("收到订单消息: {}", message.getOrderId());
        // consume message
    }
}
```

#### 顺序消费

```java
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Component
@RocketMQMessageListener(
        topic = "order-event_dev",
        consumerGroup = "order-service-orderly_dev",
        selectorExpression = "created",
        consumeMode = ConsumeMode.ORDERLY,
        consumeThreadNumber = 4,
        maxReconsumeTimes = 3
)
public class OrderEventOrderlyListener implements RocketMQListener<OrderCreatedMessage> {

    @Override
    public void onMessage(OrderCreatedMessage message) {
        // 保证同一 shardingKey 的消息按序消费
        log.info("顺序消费订单消息: {}", message.getOrderId());
    }
}
```

#### 广播消费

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
        // 每个实例都会收到一份消息，适合本地缓存刷新
        log.info("刷新本地配置: {}", message.getConfigKey());
    }
}
```

#### SQL92 过滤

需要 Broker 开启 SQL 过滤能力。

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
        log.info("收到大额支付消息: {}", message.getPaymentNo());
    }
}
```

---

## Kafka 专属章节

### Kafka 完整配置示例

```yaml
infinite.kafka:
  enabled: true

infinite.kafka.enhance:
  enabled-isolation: true
  environment: dev
  annotation-enabled: true
  default-timeout: 3000
  
  # 重试配置（消费者端）
  retry:
    enabled: true
    max-attempts: 3              # 最大重试次数（不包括首次尝试）
    initial-interval: 1000       # 初始间隔 1秒
    multiplier: 2.0              # 指数倍数
    max-interval: 10000          # 最大间隔 10秒
  
  # DLT 死信队列配置
  dlt:
    enabled: true
    suffix: ".DLT"               # DLT topic 后缀
    same-partition: true         # 发送到相同 partition
    fail-if-send-result-is-error: true  # DLT 发送失败是否抛异常
  
  # 事务配置
  transaction:
    enabled: true
    transactional-id-prefix: "kafka-tx-"
    transaction-timeout-ms: 60000  # 60秒

spring:
  kafka:
    bootstrap-servers: 127.0.0.1:9092
    
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
      acks: all
      batch-size: 32768              # 32KB
      linger-ms: 5                   # 5ms
      transaction-id-prefix: ${infinite.kafka.enhance.transaction.transactional-id-prefix}
      properties:
        enable.idempotence: true     # 开启幂等性
        retries: 3                   # 生产者重试次数
        delivery.timeout.ms: 120000
        retry.backoff.ms: 1000
        max.in.flight.requests.per.connection: 5
    
    consumer:
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.springframework.kafka.support.serializer.JsonDeserializer
      enable-auto-commit: false      # 手动提交 offset
      properties:
        spring.json.trusted.packages: "*"
    
    listener:
      ack-mode: manual               # 手动 ack
      concurrency: 3                 # 并发线程数
```

### Kafka 发送模式

框架支持 5 种发送模式（`KafkaSendMode`）：

| 模式 | 说明 | 适用场景 |
|------|------|----------|
| `SYNC` | 同步发送，等待确认 | 普通业务消息 |
| `ASYNC` | 异步发送，CompletableFuture | 高吞吐场景 |
| `ONEWAY` | 单向发送，不等待结果 | 日志收集 |
| `BATCH` | 批量发送（客户端自动 batching） | 批量通知 |
| `TRANSACTIONAL` | 事务发送（配合 @Transactional） | 数据库+消息原子性 |

### JavaConfig 发送

```java
@Service
public class OrderEventPublisher {
    private final KafkaOperations kafkaOperations;

    public OrderEventPublisher(KafkaOperations kafkaOperations) {
        this.kafkaOperations = kafkaOperations;
    }

    /**
     * 同步发送消息（基于 key 的 partition 路由）
     */
    public Object publish(OrderCreatedMessage message) {
        return kafkaOperations.send(KafkaSendRequest.builder()
                .mode(KafkaSendMode.SYNC)
                .topic("order-event")
                .key(message.getOrderId())  // 相同 key 进入相同 partition
                .payload(message)
                .timeout(Duration.ofSeconds(3))
                .build());
    }
}
```

### 注解发送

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

### Kafka 事务发送

Kafka 支持与 Spring 事务集成，保证数据库操作和消息发送的原子性。

#### 配置事务

```yaml
infinite.kafka:
  enhance:
    transaction:
      enabled: true
      transactional-id-prefix: "order-tx-"
      transaction-timeout-ms: 120000  # 120秒

spring:
  kafka:
    producer:
      transaction-id-prefix: ${infinite.kafka.enhance.transaction.transactional-id-prefix}
      properties:
        enable.idempotence: true  # 必须开启幂等性
```

#### 使用事务

```java
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final KafkaOperations kafkaOperations;

    /**
     * 在事务中发送消息
     * 如果数据库操作失败，消息也不会发送
     */
    @KafkaSend(
        mode = KafkaSendMode.TRANSACTIONAL,
        topic = "order-event",
        key = "#message.orderId",
        timing = KafkaSendTiming.AFTER_COMMIT
    )
    @Transactional
    public void createOrder(OrderMessage message) {
        // 1. 保存订单到数据库
        orderRepository.save(message);
        
        // 2. 发送消息（与数据库操作在同一事务中）
        // 如果 save 失败，整个事务回滚，消息不会发送
    }
}
```

**重要说明：**
- 必须配置 `transaction-id-prefix`
- 必须开启 `enable.idempotence: true`
- 方法必须标注 `@Transactional`
- `timing = AFTER_COMMIT` 确保事务提交后才发送

### Kafka 消费者重试和 DLT

框架自动配置 Spring Kafka 的 `DefaultErrorHandler`，支持指数退避重试和死信队列。

#### 重试机制

```yaml
infinite.kafka:
  enhance:
    retry:
      enabled: true
      max-attempts: 3              # 最大重试次数（不包括首次尝试）
      initial-interval: 1000       # 初始间隔 1秒
      multiplier: 2.0              # 指数倍数
      max-interval: 10000          # 最大间隔 10秒
```

**重试时间线：**
- 第1次失败：等待 1秒后重试
- 第2次失败：等待 2秒后重试
- 第3次失败：等待 4秒后重试
- 仍然失败：发送到 DLT Topic（如果启用）

#### DLT 死信队列

```yaml
infinite.kafka:
  enhance:
    dlt:
      enabled: true
      suffix: ".DLT"               # DLT topic 后缀
      same-partition: true         # 发送到相同 partition
      fail-if-send-result-is-error: true
```

**DLT Topic 命名规则：**
```
原始 topic: order-event
环境隔离后: order-event_dev
DLT topic: order-event_dev.DLT
```

**实现位置：** [KafkaErrorHandlingConfiguration.java](file:///D:/project/infinite/infinite-framework/infinite-spring-boot-starter-msg/src/main/java/io/adana/infinite/framework/msg/kafka/config/KafkaErrorHandlingConfiguration.java#L36-L46)

```java
private DeadLetterPublishingRecoverer deadLetterPublishingRecoverer(KafkaEnhanceProperties properties,
                                                                    KafkaTemplate<?, ?> kafkaTemplate) {
    DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
            (record, exception) -> {
                String topic = record.topic() + properties.getDlt().getSuffix();  // ← 添加 DLT 后缀
                int partition = properties.getDlt().isSamePartition() ? record.partition() : -1;
                return new TopicPartition(topic, partition);
            });
    recoverer.setFailIfSendResultIsError(properties.getDlt().isFailIfSendResultIsError());
    return recoverer;
}
```

#### 消费示例

```java
@Component
@Slf4j
public class OrderEventListener {

    /**
     * 正常消费
     * 如果抛出异常，会自动重试 3 次
     * 重试耗尽后，消息会发送到 order-event_dev.DLT
     */
    @KafkaListener(topics = "order-event_dev", groupId = "order-service_dev")
    public void onMessage(OrderCreatedMessage message) {
        log.info("收到订单消息: {}", message.getOrderId());
        processOrder(message);  // 如果抛出异常，触发重试
    }
}

/**
 * 处理死信消息
 */
@Component
@Slf4j
public class OrderEventDltListener {

    @KafkaListener(topics = "order-event_dev.DLT", groupId = "order-service-dlt_dev")
    public void onDltMessage(OrderCreatedMessage message) {
        // 记录日志或告警
        log.error("消息消费失败，已进入死信队列: orderId={}", message.getOrderId());
        // 可以持久化到数据库或发送告警通知
    }
}
```

#### 手动 Ack

```yaml
spring:
  kafka:
    listener:
      ack-mode: manual
```

```java
@Component
@Slf4j
public class OrderEventManualAckListener {

    @KafkaListener(topics = "order-event_dev", groupId = "order-service_dev")
    public void onMessage(OrderCreatedMessage message, Acknowledgment acknowledgment) {
        try {
            // 执行业务逻辑
            processOrder(message);

            // 成功后才提交 offset
            acknowledgment.acknowledge();

        } catch (Exception e) {
            // 不提交 offset，让 DefaultErrorHandler 处理重试
            log.error("消息消费失败，将触发重试: {}", message.getOrderId(), e);
            throw e; // 抛出异常触发重试机制
        }
    }
}
```

### Kafka 批量发送优化

Kafka 的批量发送是通过**客户端自动 batching** 实现的。

#### 配置批量参数

```yaml
spring:
  kafka:
    producer:
      batch-size: 32768          # 32KB 批量大小（默认 16KB）
      linger-ms: 5               # 等待 5ms 收集更多消息（默认 0ms）
```

**配置说明：**
- `batch-size`：批量大小，越大吞吐越高但延迟也越高
- `linger-ms`：等待时间，给更多消息加入批次的时间

#### 批量发送示例

```java
@Service
@RequiredArgsConstructor
public class BatchEventPublisher {
    
    private final KafkaOperations kafkaOperations;

    /**
     * 批量发送消息
     */
    public void publishBatch(List<OrderMessage> messages) {
        kafkaOperations.send(KafkaSendRequest.builder()
                .mode(KafkaSendMode.BATCH)
                .topic("order-event")
                .payloads(messages)  // List 类型
                .timeout(Duration.ofSeconds(5))
                .build());
    }
}
```

**工作原理：**
1. 应用层调用 `BATCH` 模式发送多条消息
2. Kafka 客户端根据 `batch-size` 和 `linger-ms` 自动 batching
3. 达到批量条件后一次性发送到 Broker
4. 提高网络效率，降低请求次数

**性能调优建议：**
- 高吞吐场景：增大 `batch-size` (64KB-1MB) 和 `linger-ms` (5-100ms)
- 低延迟场景：使用默认值或减小 `linger-ms` (0-5ms)
- 监控指标：关注 `record-send-rate` 和 `batch-size-avg`

### Kafka 消费监听

使用 Spring Kafka 官方 `@KafkaListener` 注解。

#### 基础消费

```java
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class OrderEventListener {

    @KafkaListener(topics = "order-event", groupId = "order-service")
    public void onMessage(OrderCreatedMessage message) {
        log.info("收到订单消息: {}", message.getOrderId());
    }
}
```

#### 并发消费

```java
@Component
@Slf4j
public class OrderEventConcurrentListener {

    @KafkaListener(
            topics = "order-event",
            groupId = "order-service",
            concurrency = "3"  // 3个并发线程
    )
    public void onMessage(OrderCreatedMessage message) {
        log.info("并发消费订单消息: {}", message.getOrderId());
    }
}
```

#### 读取 Key、Topic 和 Header

```java
import io.adana.infinite.framework.common.domain.consts.TraceConstants;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class OrderEventHeaderListener {

    @KafkaListener(topics = "order-event", groupId = "order-service")
    public void onMessage(@Payload OrderCreatedMessage message,
                          @Header(KafkaHeaders.RECEIVED_KEY) String key,
                          @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
                          @Header(name = TraceConstants.TRACE_ID, required = false) String traceId) {
        log.info("收到消息: key={}, topic={}, traceId={}, message={}", 
                key, topic, traceId, message);
    }
}
```

---

## 中间件特性对比

| 特性 | Kafka | RocketMQ |
|------|-------|----------|
| **分区机制** | Partition + Key 路由 | Queue + ShardingKey 路由 |
| **过滤方式** | 消费者自行过滤 | Tag/SQL92 服务端过滤 |
| **批量发送** | 客户端自动 batching | 手动分批（4MB限制） |
| **事务支持** | Spring 事务集成 | 半消息两阶段提交 |
| **延迟消息** | ❌ 不支持 | ✅ 18个预定义级别 |
| **顺序消息** | 单 Partition 内有序 | 单 Queue 内有序 |
| **重试机制** | 消费者端（DefaultErrorHandler） | Broker 端管理 |
| **死信队列** | DLT Topic（应用层） | DLQ（Broker 自动） |
| **消息轨迹** | 需第三方工具 | ✅ 原生支持 |
| **幂等性** | enable.idempotence | 业务层实现 |
| **适用场景** | 高吞吐、日志流、事件溯源 | 金融交易、订单流转、即时通讯 |

---

## 常见问题

### 1. 如何选择 Kafka 还是 RocketMQ？

**选择 Kafka：**
- 需要高吞吐量（百万级 TPS）
- 日志收集、指标监控
- 事件溯源、CQRS 架构
- 流式处理（配合 Kafka Streams）

**选择 RocketMQ：**
- 需要事务消息（分布式事务）
- 需要延迟消息（订单超时取消）
- 需要顺序消息（订单状态流转）
- 金融、电商核心业务

### 2. 如何保证消息不丢失？

**Kafka：**
```yaml
spring:
  kafka:
    producer:
      acks: all                    # 所有副本确认
      enable.idempotence: true     # 开启幂等性
      retries: 3                   # 重试次数
    consumer:
      enable-auto-commit: false    # 手动提交
```

**RocketMQ：**
```yaml
rocketmq:
  producer:
    retry-times-when-send-failed: 2
    retry-next-server: true
  consumer:
    acknowledge-mode: MANUAL       # 手动 ack
```

### 3. 如何处理消息重复消费？

**实现幂等性：**
```java
@Component
public class OrderEventListener {
    
    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @KafkaListener(topics = "order-event_dev", groupId = "order-service_dev")
    public void onMessage(OrderCreatedMessage message) {
        String key = "order_processed:" + message.getOrderId();
        
        // 使用 SETNX 实现幂等性
        Boolean isFirst = redisTemplate.opsForValue()
                .setIfAbsent(key, "1", 24, TimeUnit.HOURS);
        
        if (Boolean.TRUE.equals(isFirst)) {
            // 首次处理
            processOrder(message);
        } else {
            // 重复消息，忽略
            log.debug("Duplicate message ignored: {}", message.getOrderId());
        }
    }
}
```

### 4. 环境隔离对 Topic 和 ConsumerGroup 的影响

**场景：** 开发、测试、生产环境共用同一个 Kafka/RocketMQ 集群

**配置：**
```yaml
# application-dev.yml
spring:
  profiles:
    active: dev

infinite.kafka:
  enhance:
    enabled-isolation: true

infinite.rocketmq:
  enhance:
    enabled-isolation: true
```

**效果：**
| 环境 | Topic | ConsumerGroup |
|------|-------|---------------|
| 开发 | `order-event_dev` | `order-service_dev` |
| 测试 | `order-event_test` | `order-service_test` |
| 生产 | `order-event_prod` | `order-service_prod` |

**优势：**
- 各环境消息完全隔离，互不干扰
- 无需修改代码，自动添加环境后缀
- 支持多环境共用集群，节省资源

### 5. 性能监控和调优

框架内置了性能监控日志，可以在 DEBUG 级别查看：

```yaml
logging:
  level:
    io.adana.infinite.framework.msg: DEBUG
```

输出示例：
```
DEBUG - Kafka message sent successfully: topic=order-event, mode=SYNC, elapsed=15ms
DEBUG - RocketMQ message sent successfully: topic=order-event, tag=created, mode=ORDERLY, elapsed=8ms
```

**调优建议：**
- Kafka：增加 `batch-size` 和 `linger-ms` 提高吞吐
- RocketMQ：调整 `retry-times-when-send-failed` 平衡可靠性和延迟
- 两者：合理设置超时时间，避免长时间阻塞

---

## 通用规范
- 消息体建议提供稳定业务 key，便于顺序消息、幂等处理和控制台排查
- 推荐使用 `BaseMessage` 作为消息基类，自动处理 traceId、key 等字段
- 环境隔离功能对所有 topic 和 consumerGroup 透明生效
