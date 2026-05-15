# Infinite Spring Boot Starter Msg

基于 `rocketmq-spring-boot-starter` 的 RocketMQ 增强 starter。当前实现只保留一套发送入口：JavaConfig 使用 `RocketMQOperations`，注解使用 `@RocketMQSend`，两者最终都会构造 `RocketMQSendRequest` 并走同一条发送链路。

## 配置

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
      enabled: true
```

启用环境隔离后，生产和消费使用同一个 `RocketMQDestinationResolver`，topic 和 consumerGroup 会统一追加环境后缀。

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

## 注解消费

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
