# Infinite Spring Boot Starter Msg

基于 `rocketmq-spring-boot-starter` 和 `spring-kafka` 的消息中间件增强 starter。提供统一发送入口：JavaConfig 使用 `RocketMQOperations`/`KafkaOperations`，注解使用 `@RocketMQSend`/`@KafkaSend`，两者最终都会构造对应的 SendRequest 并走同一条发送链路。

## 核心特性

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
- ✅ **消费者重试**：Spring Kafka DefaultErrorHandler
- ✅ **死信队列**：DLT Topic 自动管理
- ✅ **幂等性**：enable.idempotence 支持

### 通用特性
- ✅ **注解驱动**：通过 `@RocketMQSend` / `@KafkaSend` 简化生产端发送
- ✅ **环境隔离**：自动为 topic 和 consumerGroup 添加环境后缀
- ✅ **链路追踪**：自动注入 traceId，与 SkyWalking 集成
- ✅ **条件过滤**：支持 SpEL 表达式进行消息过滤
- ✅ **异常策略**：灵活的异常处理策略（抛出/记录日志/忽略）
- ✅ **发送时机**：支持方法返回后或事务提交后发送
- ✅ **性能监控**：内置发送耗时统计和日志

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

### 顺序消息增强

框架提供了 `OrderlyMessageHelper` 工具类，提供顺序消息的高级特性：

```java
@Service
public class OrderEventPublisher {
    private final OrderlyMessageHelper orderlyHelper;

    public OrderEventPublisher(OrderlyMessageHelper orderlyHelper) {
        this.orderlyHelper = orderlyHelper;
    }

    public void publishBatch(List<OrderMessage> messages, String orderId) {
        // 批量发送顺序消息，带超时控制
        orderlyHelper.sendBatchOrderly(
            "order-event:created",
            messages,
            orderId  // shardingKey
        );
    }
}
```

**顺序消息保证机制：**
- 自动验证 shardingKey 不为空
- 超时控制避免无限等待
- 失败重试策略（可配置）
- 挂起时间限制（避免阻塞）

### 批量消息 - JavaConfig 完整示例

#### 方式 A: 使用注解发送批量消息

```java
@Service
public class BatchMessageService {
    
    @RocketMQSend(
        mode = SendMode.BATCH,
        topic = "order-topic",
        tag = "batch",
        payload = "#messages",  // List 类型
        batchSize = 50           // 每批 50 条
    )
    public void sendBatchMessages(List<OrderMessage> messages) {
        log.info("批量发送 {} 条消息", messages.size());
    }
}
```

#### 方式 B: 使用 JavaConfig 发送批量消息（推荐）

```java
@Service
public class BatchEventPublisher {
    
    private final RocketMQOperations rocketMQOperations;
    
    public BatchEventPublisher(RocketMQOperations rocketMQOperations) {
        this.rocketMQOperations = rocketMQOperations;
    }
    
    /**
     * 批量发送消息（手动分批）
     */
    public void publishBatch(List<OrderMessage> messages) {
        int batchSize = 100;  // 每批 100 条
        int totalSize = messages.size();
        
        for (int i = 0; i < totalSize; i += batchSize) {
            int endIndex = Math.min(i + batchSize, totalSize);
            List<OrderMessage> batch = messages.subList(i, endIndex);
            
            try {
                SendResult result = (SendResult) rocketMQOperations.send(
                    RocketMQSendRequest.builder()
                        .mode(SendMode.BATCH)
                        .topic("order-event")
                        .tag("batch")
                        .payload(batch)  // List 类型
                        .timeout(Duration.ofSeconds(5))
                        .build()
                );
                
                log.info("批次发送成功: offset={}, msgId={}", 
                    result.getQueueOffset(), result.getMsgId());
                    
            } catch (Exception e) {
                log.error("批次发送失败: start={}, end={}", i, endIndex, e);
                throw e;
            }
        }
    }
}
```

#### 批量消息注意事项

**1. RocketMQ 批量限制：**
- 单批消息总大小不超过 **4MB**
- 建议每批 **100-500** 条消息
- 所有消息必须有相同的 topic 和 tag

**2. 手动分批逻辑：**
```java
private static final int MAX_BATCH_SIZE = 100;
private static final int MAX_BATCH_BYTES = 4 * 1024 * 1024;  // 4MB

public void smartPublish(List<OrderMessage> messages) {
    // 按大小分批
    List<List<OrderMessage>> batches = splitBySize(messages, MAX_BATCH_SIZE, MAX_BATCH_BYTES);
    
    for (List<OrderMessage> batch : batches) {
        rocketMQOperations.send(RocketMQSendRequest.builder()
            .mode(SendMode.BATCH)
            .topic("order-event")
            .payload(batch)
            .build());
    }
}

private List<List<OrderMessage>> splitBySize(List<OrderMessage> messages, 
                                              int maxCount, int maxBytes) {
    List<List<OrderMessage>> batches = new ArrayList<>();
    List<OrderMessage> currentBatch = new ArrayList<>();
    int currentSize = 0;
    
    for (OrderMessage message : messages) {
        int messageSize = estimateMessageSize(message);
        
        if (currentBatch.size() >= maxCount || currentSize + messageSize > maxBytes) {
            batches.add(new ArrayList<>(currentBatch));
            currentBatch.clear();
            currentSize = 0;
        }
        
        currentBatch.add(message);
        currentSize += messageSize;
    }
    
    if (!currentBatch.isEmpty()) {
        batches.add(currentBatch);
    }
    
    return batches;
}

private int estimateMessageSize(OrderMessage message) {
    // 简单估算：序列化后的字节数
    return JSON.toJSONString(message).getBytes().length;
}
```

**3. 性能优化建议：**
- 监控批次大小和发送耗时
- 根据网络情况调整批次大小
- 考虑异步批量发送提高吞吐量

### 批量消息 - JavaConfig 完整示例

#### 方式 A: 使用注解发送批量消息

```java
@Service
public class BatchMessageService {
    
    @RocketMQSend(
        mode = SendMode.BATCH,
        topic = "order-topic",
        tag = "batch",
        payload = "#messages",  // List 类型
        batchSize = 50           // 每批 50 条
    )
    public void sendBatchMessages(List<OrderMessage> messages) {
        log.info("批量发送 {} 条消息", messages.size());
    }
}
```

#### 方式 B: 使用 JavaConfig 发送批量消息（推荐）

```java
@Service
public class BatchEventPublisher {
    
    private final RocketMQOperations rocketMQOperations;
    
    public BatchEventPublisher(RocketMQOperations rocketMQOperations) {
        this.rocketMQOperations = rocketMQOperations;
    }
    
    /**
     * 批量发送消息（自动分批）
     */
    public void publishBatchMessages(List<OrderMessage> messages) {
        SendResult result = (SendResult) rocketMQOperations.send(
            RocketMQSendRequest.builder()
                .mode(SendMode.BATCH)
                .topic("order-topic")
                .tag("batch")
                .payloads(messages)          // List 类型
                .batchSize(50)               // 每批 50 条，超过会自动分批
                .timeout(Duration.ofSeconds(5))
                .build()
        );
        
        log.info("批量消息发送成功: msgId={}", result.getMsgId());
    }
}
```

#### 方式 C: 手动控制分批（高级用法）

```java
@Service
@Slf4j
public class SmartBatchPublisher {
    
    private final RocketMQOperations rocketMQOperations;
    
    // RocketMQ 批量消息大小限制（4MB）
    private static final int MAX_BATCH_SIZE = 100;
    
    public SmartBatchPublisher(RocketMQOperations rocketMQOperations) {
        this.rocketMQOperations = rocketMQOperations;
    }
    
    /**
     * 智能批量发送（根据消息大小自动调整批次）
     */
    public BatchSendResult smartBatchSend(List<OrderMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            throw new IllegalArgumentException("消息列表不能为空");
        }
        
        List<SendResult> results = new ArrayList<>();
        int totalSent = 0;
        int failedCount = 0;
        
        // 分批发送
        for (int i = 0; i < messages.size(); i += MAX_BATCH_SIZE) {
            List<OrderMessage> batch = messages.subList(
                i, 
                Math.min(i + MAX_BATCH_SIZE, messages.size())
            );
            
            try {
                SendResult result = (SendResult) rocketMQOperations.send(
                    RocketMQSendRequest.builder()
                        .mode(SendMode.BATCH)
                        .topic("order-topic")
                        .tag("batch")
                        .payloads(batch)
                        .key(batch.get(0).getOrderId()) // 使用第一条的 key
                        .timeout(Duration.ofSeconds(5))
                        .build()
                );
                
                results.add(result);
                totalSent += batch.size();
                
                log.debug("批次发送成功: batch={}, size={}, offset={}", 
                    i / MAX_BATCH_SIZE + 1, batch.size(), result.getQueueOffset());
                
            } catch (Exception e) {
                failedCount += batch.size();
                log.error("批次发送失败: batch={}, size={}", 
                    i / MAX_BATCH_SIZE + 1, batch.size(), e);
                
                // 可选：重试失败的批次
                retryFailedBatch(batch, e);
            }
        }
        
        return new BatchSendResult(totalSent, failedCount, results);
    }
    
    /**
     * 重试失败的批次（降级为单条发送）
     */
    private void retryFailedBatch(List<OrderMessage> batch, Exception originalError) {
        log.warn("重试失败的批次: size={}", batch.size());
        
        try {
            // 降级为单条发送
            for (OrderMessage message : batch) {
                rocketMQOperations.send(
                    RocketMQSendRequest.builder()
                        .mode(SendMode.SYNC)
                        .topic("order-topic")
                        .payload(message)
                        .key(message.getOrderId())
                        .timeout(Duration.ofSeconds(3))
                        .build()
                );
            }
            log.info("降级单条发送成功: count={}", batch.size());
        } catch (Exception e) {
            log.error("降级发送也失败", e);
            throw new IllegalStateException("批量消息发送完全失败", originalError);
        }
    }
    
    /**
     * 批量发送结果
     */
    @Data
    @AllArgsConstructor
    public static class BatchSendResult {
        private int successCount;
        private int failedCount;
        private List<SendResult> results;
        
        public boolean isAllSuccess() {
            return failedCount == 0;
        }
    }
}
```

**批量消息最佳实践：**
- ✅ 批量大小建议 50-100 条/批
- ✅ 总大小不超过 4MB（RocketMQ 限制）
- ✅ 设置合理的超时时间（5-10秒）
- ✅ 实现失败重试和降级策略
- ✅ 监控批量发送的成功率和延迟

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

**注意：** 事务消息的检查次数和回查间隔由 RocketMQ Broker 端配置控制，不在客户端配置。

### 事务消息 - JavaConfig 完整示例

#### 方案 1: 实现事务执行器

```java
@Component
public class OrderTransactionExecutor implements RocketMQLocalTransactionExecutor {
    
    @Autowired
    private OrderRepository orderRepository;
    
    /**
     * 执行本地事务
     */
    @Override
    public LocalTransactionState execute(Message message, Object arg) {
        try {
            // 1. 解析消息
            OrderMessage order = (OrderMessage) message.getPayload();
            
            // 2. 执行本地事务（保存订单）
            orderRepository.save(order);
            
            log.info("订单本地事务执行成功: {}", order.getOrderId());
            return LocalTransactionState.COMMIT_MESSAGE;
            
        } catch (Exception e) {
            log.error("本地事务执行失败", e);
            return LocalTransactionState.ROLLBACK_MESSAGE;
        }
    }
    
    /**
     * Broker 回查事务状态
     */
    @Override
    public LocalTransactionState check(MessageExt message) {
        try {
            // 1. 从消息中获取业务 ID
            String keys = message.getKeys();
            
            // 2. 查询本地事务是否成功
            Order order = orderRepository.findByOrderId(keys);
            
            // 3. 根据查询结果返回状态
            if (order != null) {
                log.debug("事务状态检查成功: {}", keys);
                return LocalTransactionState.COMMIT_MESSAGE;
            } else {
                log.warn("事务状态未知: {}", keys);
                return LocalTransactionState.UNKNOW;
            }
            
        } catch (Exception e) {
            log.error("事务状态检查失败", e);
            return LocalTransactionState.UNKNOW;
        }
    }
}
```

#### 方案 2: 使用注解方式发送事务消息

```java
@Service
public class OrderService {
    
    @RocketMQSend(
        mode = SendMode.TRANSACTION,
        topic = "order-topic",
        tag = "created",
        payload = "#order",
        key = "#order.orderId",
        transactionArg = "#order"  // 传递给 executor 的参数
    )
    @Transactional
    public void createOrder(OrderMessage order) {
        // 业务逻辑（可选，因为 executor 中已经处理了）
        log.info("创建订单: {}", order.getOrderId());
    }
}
```

#### 方案 3: 使用 JavaConfig 方式发送事务消息

```java
@Service
public class OrderEventPublisher {
    
    private final RocketMQOperations rocketMQOperations;
    
    public OrderEventPublisher(RocketMQOperations rocketMQOperations) {
        this.rocketMQOperations = rocketMQOperations;
    }
    
    public void publishTransactionMessage(OrderMessage order) {
        // 发送事务消息
        TransactionSendResult result = (TransactionSendResult) 
            rocketMQOperations.send(RocketMQSendRequest.builder()
                .mode(SendMode.TRANSACTION)
                .topic("order-topic")
                .tag("created")
                .payload(order)
                .key(order.getOrderId())
                .transactionArg(order)  // 传递给 executor
                .timeout(Duration.ofSeconds(3))
                .build());
        
        log.info("事务消息发送结果: {}", result.getLocalTransactionState());
    }
}
```

#### 方案 4: 多个 Executor 时的选择

```java
// Executor 1: 订单事务
package io.adana.infinite.system.biz.mq.executor;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.adana.infinite.framework.msg.rocketmq.core.RocketMQLocalTransactionExecutor;
import io.adana.infinite.system.biz.repository.OrderRepository;
import io.adana.infinite.system.api.model.OrderMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.LocalTransactionState;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.common.message.MessageExt;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 订单事务执行器
 * <p>
 * 负责订单创建相关的本地事务处理和状态检查
 * </p>
 */
@Slf4j
@Component("orderTransactionExecutor")  // ← Bean 名称，用于注解中引用
@RequiredArgsConstructor
public class OrderTransactionExecutor implements RocketMQLocalTransactionExecutor {

    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;

    /**
     * 执行本地事务（发送半消息后立即调用）
     *
     * @param message RocketMQ 消息对象
     * @param arg     从 @RocketMQSend 的 transactionArg 传入的参数
     * @return 事务状态：COMMIT / ROLLBACK / UNKNOW
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public LocalTransactionState execute(Message message, Object arg) {
        try {
            // 方式1: 从 arg 参数获取业务数据（推荐）
            if (arg instanceof OrderMessage order) {
                return processOrderCreation(order);
            }

            // 方式2: 从 message body 解析（备选方案）
            String body = new String(message.getBody());
            OrderMessage order = objectMapper.readValue(body, OrderMessage.class);
            return processOrderCreation(order);

        } catch (Exception e) {
            log.error("订单本地事务执行失败, keys={}", message.getKeys(), e);
            return LocalTransactionState.ROLLBACK_MESSAGE;
        }
    }

    /**
     * Broker 回查事务状态（当 execute 返回后网络异常或应用重启时触发）
     *
     * @param message RocketMQ 消息对象
     * @return 事务状态
     */
    @Override
    public LocalTransactionState check(MessageExt message) {
        try {
            // 从消息 key 或 properties 中获取业务 ID
            String orderId = message.getKeys();

            if (orderId == null || orderId.isEmpty()) {
                // 尝试从用户属性中获取
                orderId = message.getUserProperty("orderId");
            }

            if (orderId == null) {
                log.warn("消息缺少业务ID, msgId={}", message.getMsgId());
                return LocalTransactionState.UNKNOW;
            }

            // 查询本地数据库，判断订单是否已创建
            boolean orderExists = orderRepository.existsByOrderId(orderId);

            if (orderExists) {
                log.info("事务状态检查成功，订单已存在: orderId={}", orderId);
                return LocalTransactionState.COMMIT_MESSAGE;
            } else {
                log.warn("事务状态未知，订单不存在: orderId={}", orderId);
                return LocalTransactionState.UNKNOW;  // 继续等待下次回查
            }

        } catch (Exception e) {
            log.error("事务状态检查异常, msgId={}", message.getMsgId(), e);
            return LocalTransactionState.UNKNOW;
        }
    }

    /**
     * 处理订单创建的核心逻辑
     */
    private LocalTransactionState processOrderCreation(OrderMessage order) {
        log.info("开始执行订单创建事务: orderId={}, userId={}",
                order.getOrderId(), order.getUserId());

        // 1. 幂等性检查（防止重复消费）
        if (orderRepository.existsByOrderId(order.getOrderId())) {
            log.warn("订单已存在，跳过创建: orderId={}", order.getOrderId());
            return LocalTransactionState.COMMIT_MESSAGE;
        }

        // 2. 业务校验
        validateOrder(order);

        // 3. 保存订单到数据库
        orderRepository.save(order);

        log.info("订单创建成功: orderId={}", order.getOrderId());
        return LocalTransactionState.COMMIT_MESSAGE;
    }

    /**
     * 订单业务校验
     */
    private void validateOrder(OrderMessage order) {
        if (order.getAmount() == null || order.getAmount().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("订单金额必须大于0");
        }
        if (order.getUserId() == null || order.getUserId().isEmpty()) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        // 更多校验逻辑...
    }
}

// Executor 2: 支付事务
/**
 * 支付事务执行器
 * <p>
 * 负责支付完成相关的本地事务处理和状态检查
 * </p>
 */
@Slf4j
@Component("paymentTransactionExecutor")  // ← 独立的 Bean 名称
@RequiredArgsConstructor
public class PaymentTransactionExecutor implements RocketMQLocalTransactionExecutor {
    private final PaymentRepository paymentRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LocalTransactionState execute(Message message, Object arg) {
        try {
            PaymentMessage payment;

            if (arg instanceof PaymentMessage p) {
                payment = p;
            } else {
                String body = new String(message.getBody());
                payment = objectMapper.readValue(body, PaymentMessage.class);
            }

            return processPayment(payment);

        } catch (Exception e) {
            log.error("支付本地事务执行失败, keys={}", message.getKeys(), e);
            return LocalTransactionState.ROLLBACK_MESSAGE;
        }
    }

    @Override
    public LocalTransactionState check(MessageExt message) {
        try {
            String paymentNo = message.getKeys();

            if (paymentNo == null) {
                paymentNo = message.getUserProperty("paymentNo");
            }

            if (paymentNo == null) {
                return LocalTransactionState.UNKNOW;
            }

            // 查询支付记录是否存在
            boolean paymentExists = paymentRepository.existsByPaymentNo(paymentNo);

            if (paymentExists) {
                log.info("支付事务状态检查成功: paymentNo={}", paymentNo);
                return LocalTransactionState.COMMIT_MESSAGE;
            } else {
                log.warn("支付事务状态未知: paymentNo={}", paymentNo);
                return LocalTransactionState.UNKNOW;
            }

        } catch (Exception e) {
            log.error("支付事务状态检查异常, msgId={}", message.getMsgId(), e);
            return LocalTransactionState.UNKNOW;
        }
    }

    private LocalTransactionState processPayment(PaymentMessage payment) {
        log.info("开始执行支付事务: paymentNo={}, orderId={}",
                payment.getPaymentNo(), payment.getOrderId());

        // 1. 幂等性检查
        if (paymentRepository.existsByPaymentNo(payment.getPaymentNo())) {
            log.warn("支付记录已存在: paymentNo={}", payment.getPaymentNo());
            return LocalTransactionState.COMMIT_MESSAGE;
        }

        // 2. 业务校验
        validatePayment(payment);

        // 3. 保存支付记录
        payment.setPayTime(LocalDateTime.now());
        payment.setStatus("SUCCESS");
        paymentRepository.save(payment);

        // 4. （可选）更新订单支付状态
        // orderRepository.updatePaymentStatus(payment.getOrderId(), "PAID");

        log.info("支付处理成功: paymentNo={}", payment.getPaymentNo());
        return LocalTransactionState.COMMIT_MESSAGE;
    }

    private void validatePayment(PaymentMessage payment) {
        if (payment.getAmount() == null || payment.getAmount().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("支付金额必须大于0");
        }
        if (payment.getPaymentNo() == null || payment.getPaymentNo().isEmpty()) {
            throw new IllegalArgumentException("支付单号不能为空");
        }
        // 更多校验...
    }
}

@Service
@RequiredArgsConstructor
public class OrderService {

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
        transactionArg = "@orderTransactionExecutor"  // ← 指定订单执行器
    )
    @Transactional
    public OrderMessage createOrder(OrderMessage order) {
        // 这里的业务逻辑可选
        // 主要逻辑在 OrderTransactionExecutor.execute() 中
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
        transactionArg = "@paymentTransactionExecutor"  // ← 指定支付执行器
    )
    @Transactional
    public PaymentMessage processPayment(PaymentMessage payment) {
        log.info("处理支付请求: {}", payment.getPaymentNo());
        return payment;
    }
}

```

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

支持模式：`SYNC`、`ASYNC`、`ONEWAY`、`BATCH`、`TRANSACTIONAL`。

### Kafka 事务发送

Kafka 支持与 Spring 事务集成，保证数据库操作和消息发送的原子性：

```java
@Service
public class OrderService {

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
        // 如果数据库操作失败，消息也不会发送
    }
}
```

**配置 Kafka 事务：**

```yaml
kafka:
  enhance:
    transaction:
      enabled: true
      transactional-id-prefix: "order-tx-"
      transaction-timeout-ms: 120000  # 120秒

spring:
  kafka:
    producer:
      transaction-id-prefix: ${kafka.enhance.transaction.transactional-id-prefix}
      properties:
        enable.idempotence: true  # 开启幂等性
```

### Kafka 消费者重试和 DLT

框架自动配置 Spring Kafka 的 `DefaultErrorHandler`，支持指数退避重试和死信队列：

```yaml
kafka:
  enhance:
    retry:
      enabled: true
      max-attempts: 3              # 最大重试次数
      initial-interval: 1000       # 初始间隔 1秒
      multiplier: 2.0              # 指数倍数
      max-interval: 10000          # 最大间隔 10秒
    dlt:
      enabled: true
      suffix: ".DLT"               # DLT topic 后缀
      same-partition: true         # 发送到相同 partition
```

**消费示例：**

```java
@Component
public class OrderEventListener {

    @KafkaListener(topics = "order-event_dev", groupId = "order-service_dev")
    public void onMessage(OrderCreatedMessage message) {
        // 如果抛出异常，会自动重试 3 次
        // 重试耗尽后，消息会发送到 order-event_dev.DLT
        processOrder(message);
    }
}

// 处理死信消息
@Component
public class OrderEventDltListener {

    @KafkaListener(topics = "order-event_dev.DLT", groupId = "order-service-dlt_dev")
    public void onDltMessage(OrderCreatedMessage message) {
        // 记录日志或告警
        log.error("消息消费失败，已进入死信队列: {}", message.getOrderId());
    }
}
```

**重试策略：**
- 第1次失败：等待 1秒后重试
- 第2次失败：等待 2秒后重试
- 第3次失败：等待 4秒后重试
- 仍然失败：发送到 DLT Topic

### Kafka 批量发送优化

Kafka 的批量发送是通过**客户端自动 batching** 实现的，需要在 Spring Kafka 原生配置中设置：

```yaml
spring:
  kafka:
    producer:
      batch-size: 32768          # 32KB 批量大小(默认 16KB)
      linger-ms: 5               # 等待 5ms 收集更多消息(默认 0ms)
```

**配置说明：**
- `batch-size`: 批量大小，越大吞吐越高但延迟也越高
- `linger-ms`: 等待时间，给更多消息加入批次的时间

**批量发送示例：**

```java
@Service
public class BatchEventPublisher {
    private final KafkaOperations kafkaOperations;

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

## 企业级配置最佳实践

### RocketMQ 完整配置示例

```yaml
rocketmq:
  enabled: true
  name-server: 127.0.0.1:9876
  producer:
    group: order-service-producer
    send-message-timeout: 3000
    retry-times-when-send-failed: 2
    retry-times-when-send-async-failed: 2
    retry-next-server: true
  
  enhance:
    enabled-isolation: true
    environment: dev
    annotation-enabled: true
    default-timeout: 3000
    
    # 顺序消息配置
    orderly:
      retry-interval-ms: 1000
      suspend-max-time-ms: 60000
```

### Kafka 完整配置示例

```yaml
kafka:
  enabled: true
  bootstrap-servers: 127.0.0.1:9092
  
  enhance:
    enabled-isolation: true
    environment: dev
    annotation-enabled: true
    default-timeout: 3000
    
    # 重试配置
    retry:
      enabled: true
      max-attempts: 3
      initial-interval: 1000
      multiplier: 2.0
      max-interval: 10000
    
    # DLT 配置
    dlt:
      enabled: true
      suffix: ".DLT"
      same-partition: true
      fail-if-send-result-is-error: true
    
    # 批量发送配置
    batch:
      size: 32768            # 32KB
      linger-ms: 5
    
    # 事务配置
    transaction:
      enabled: true
      transactional-id-prefix: "order-tx-"
      transaction-timeout-ms: 120000

spring:
  kafka:
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
      acks: all
      batch-size: 32768              # 32KB
      linger-ms: 5                   # 5ms
      transaction-id-prefix: ${kafka.enhance.transaction.transactional-id-prefix}
      properties:
        enable.idempotence: true
        retries: 3
        delivery.timeout.ms: 120000
        retry.backoff.ms: 1000
        max.in.flight.requests.per.connection: 5
    
    consumer:
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.springframework.kafka.support.serializer.JsonDeserializer
      enable-auto-commit: false
      properties:
        spring.json.trusted.packages: "*"
    
    listener:
      ack-mode: manual
      concurrency: 3
```

## 中间件特性对比

| 特性 | Kafka | RocketMQ |
|------|-------|----------|
| **分区机制** | Partition + Key 路由 | Queue + ShardingKey 路由 |
| **过滤方式** | 消费者自行过滤 | Tag/SQL92 服务端过滤 |
| **批量发送** | 客户端自动 batching | 手动分批(4MB限制) |
| **事务支持** | Spring 事务集成 | 半消息两阶段提交 |
| **延迟消息** | ❌ 不支持 | ✅ 18个预定义级别 |
| **顺序消息** | 单 Partition 内有序 | 单 Queue 内有序 |
| **重试机制** | 消费者端(DefaultErrorHandler) | Broker 端管理 |
| **死信队列** | DLT Topic(应用层) | DLQ(Broker 自动) |
| **消息轨迹** | 需第三方工具 | ✅ 原生支持 |
| **幂等性** | enable.idempotence | 业务层实现 |
| **适用场景** | 高吞吐、日志流、事件溯源 | 金融交易、订单流转、即时通讯 |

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

### 4. 性能监控和调优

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

