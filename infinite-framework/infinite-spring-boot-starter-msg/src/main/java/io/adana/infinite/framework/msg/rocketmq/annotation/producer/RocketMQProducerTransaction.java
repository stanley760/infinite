package io.adana.infinite.framework.msg.rocketmq.annotation.producer;

import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQMessageHandler;
import io.adana.infinite.framework.msg.rocketmq.template.TransactionSendResultCallback;

import java.lang.annotation.*;

/**
 * RocketMQ事务消息发送注解
 * <p>
 * 使用此注解的方法在执行后会向RocketMQ发送事务消息。
 * 事务消息用于保证分布式事务的最终一致性。
 * </p>
 *
 * <p>事务消息流程：</p>
 * <ol>
 *   <li>发送半消息（Half Message）到RocketMQ</li>
 *   <li>执行本地事务（通过transactionExecutor指定的Bean）</li>
 *   <li>提交或回滚消息（根据本地事务执行结果）</li>
 *   <li>RocketMQ回查事务状态（如未收到确认）</li>
 * </ol>
 *
 * <p>示例：</p>
 * <pre>{@code
 * // 1. 定义事务执行器
 * @Component("paymentTransactionExecutor")
 * public class PaymentTransactionExecutor implements TransactionSendResultCallback<PaymentMessage> {
 *
 *     @Override
 *     public LocalTransactionState executeLocalTransaction(PaymentMessage message) {
 *         try {
 *             // 执行本地事务：更新支付状态
 *             paymentService.updatePaymentStatus(message);
 *             return LocalTransactionState.COMMIT_MESSAGE;
 *         } catch (Exception e) {
 *             return LocalTransactionState.ROLLBACK_MESSAGE;
 *         }
 *     }
 *
 *     @Override
 *     public LocalTransactionState checkLocalTransaction() {
 *         // 回查本地事务状态
 *         return paymentService.checkPaymentStatus()
 *             ? LocalTransactionState.COMMIT_MESSAGE
 *             : LocalTransactionState.ROLLBACK_MESSAGE;
 *     }
 * }
 *
 * // 2. 使用事务消息注解
 * @Service
 * public class PaymentService {
 *
 *     @RocketMQSendTransaction(
 *         topic = "payment-topic",
 *         tag = "payment-completed",
 *         transactionExecutor = "paymentTransactionExecutor"
 *     )
 *     public void completePayment(PaymentMessage message) {
 *         // 方法执行后发送事务消息
 *     }
 * }
 * }</pre>
 *
 * @author stanley
 * @version v1.0
 * @see RocketMQProducer
 * @see TransactionSendResultCallback
 * @see RocketMQMessageHandler
 * @since 1.0.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RocketMQProducerTransaction {

    /**
     * RocketMQ Topic名称
     * <p>支持SpEL表达式，用法同{@link RocketMQProducer#topic()}</p>
     *
     * @return Topic名称或SpEL表达式
     */
    String topic();

    /**
     * RocketMQ Tag名称
     * <p>支持SpEL表达式，用法同{@link RocketMQProducer#tag()}</p>
     *
     * @return Tag名称或SpEL表达式
     */
    String tag() default "";

    /**
     * 事务执行器Bean名称
     * <p>该Bean必须实现{@link TransactionSendResultCallback}接口</p>
     * <p>用于执行本地事务和回查事务状态</p>
     *
     * @return 事务执行器Bean名称
     */
    String transactionExecutor();

    /**
     * 条件表达式
     * <p>用法同{@link RocketMQProducer#condition()}</p>
     *
     * @return SpEL条件表达式
     */
    String condition() default "";
}
