package io.adana.infinite.framework.msg.rocketmq.listener;

import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQConsumer;
import io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQMessageHandler;
import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.util.StringUtils;

import java.lang.reflect.Method;

/**
 * 基于注解的RocketMQ监听器包装器
 * <p>
 * 这个类是 {@link RocketMQMessageListener} 的子类，
 * 用于包装使用 {@link io.adana.infinite.framework.msg.rocketmq.annotation.consumer.RocketMQConsumer} 注解的消费者Bean。
 * </p>
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Slf4j
public class AnnotationRocketMQListener<T extends BaseMQMessage> extends RocketMQMessageListener<T> {

    private final Object consumerBean;
    private final Method handlerMethod;
    private final boolean throwExceptionFromAnnotation;
    private final Boolean enableRetryFromAnnotation;

    /**
     * RocketMQ 配置信息
     */
    private final String nameServer;
    private final String topic;
    private final String consumerGroup;
    private final String selectorExpression;

    /**
     * SpEL 表达式解析器，用于条件表达式求值
     */
    private final ExpressionParser expressionParser = new SpelExpressionParser();

    public AnnotationRocketMQListener(String nameServer,
                                      String topic,
                                      String consumerGroup,
                                      Object consumerBean,
                                      Method handlerMethod,
                                      String selectorExpression,
                                      boolean throwException,
                                      Boolean enableRetry) {
        this.nameServer = nameServer;
        this.topic = topic;
        this.consumerGroup = consumerGroup;
        this.consumerBean = consumerBean;
        this.handlerMethod = handlerMethod;
        this.selectorExpression = selectorExpression;
        this.throwExceptionFromAnnotation = throwException;
        this.enableRetryFromAnnotation = enableRetry;
    }

    /**
     * 获取 Name Server 地址
     */
    public String getNameServer() {
        return nameServer;
    }

    /**
     * 获取 Topic
     */
    public String getTopic() {
        return topic;
    }

    /**
     * 获取消费者组
     */
    public String getConsumerGroup() {
        return consumerGroup;
    }

    /**
     * 获取选择器表达式（Tag）
     */
    public String getSelectorExpression() {
        return selectorExpression;
    }

    @Override
    protected void handleMessage(T message) throws Exception {
        try {
            // 获取处理方法上的注解
            RocketMQMessageHandler handlerAnnotation = handlerMethod.getAnnotation(RocketMQMessageHandler.class);

            // 检查条件表达式，使用SpEL表达式解析
            String condition = handlerAnnotation != null ? handlerAnnotation.condition() : "";
            if (StringUtils.hasText(condition) && !evaluateCondition(condition, message)) {
                log.info("消息不满足条件表达式，跳过处理: {}", condition);
                return;
            }

            // 调用用户的处理方法
            handlerMethod.invoke(consumerBean, message);

        } catch (Exception e) {
            if (throwException()) {
                log.error("消息处理失败，将触发RocketMQ重试", e);
                throw e;
            } else {
                log.error("消息处理失败，但不触发重试", e);
            }
        }
    }

    @Override
    protected void handleMaxRetriesExceeded(T message) {
        log.error("消息超过最大重试次数，消息key: {}, 内容: {}", message.getKey(), message);
        // 可以根据需要实现DLQ（死信队列）逻辑
        // 或者记录到数据库以便后续人工处理
        // 例如：failedMessageService.save(message);
    }

    @Override
    protected boolean filter(T message) {
        // 可以在这里实现全局的过滤逻辑
        // 目前不过滤，返回false表示不过滤
        return false;
    }

    @Override
    protected boolean isRetry() {
        // 优先使用方法级别的配置
        if (enableRetryFromAnnotation != null) {
            return enableRetryFromAnnotation;
        }

        // 方法级别没有配置，尝试从类级别获取
        RocketMQConsumer classAnnotation = consumerBean.getClass()
                .getAnnotation(RocketMQConsumer.class);
        if (classAnnotation != null) {
            return classAnnotation.enableCustomRetry();
        }

        // 默认不启用自定义重试
        return false;
    }

    @Override
    protected boolean throwException() {
        return throwExceptionFromAnnotation;
    }

    @Override
    protected int getMaxRetryTimes() {
        // 尝试从类注解获取配置
        RocketMQConsumer classAnnotation = consumerBean.getClass()
                .getAnnotation(RocketMQConsumer.class);
        if (classAnnotation != null && classAnnotation.enableCustomRetry()) {
            return classAnnotation.maxRetryTimes();
        }

        // 使用默认值
        return super.getMaxRetryTimes();
    }

    @Override
    protected int getDelayLevel() {
        // 尝试从类注解获取配置
        RocketMQConsumer classAnnotation = consumerBean.getClass()
                .getAnnotation(RocketMQConsumer.class);
        if (classAnnotation != null && classAnnotation.enableCustomRetry()) {
            // 将秒数转换为延迟等级（简化版，实际可能需要更复杂的映射）
            int retryDelaySeconds = classAnnotation.retryDelaySeconds();
            return convertSecondsToDelayLevel(retryDelaySeconds);
        }

        // 使用默认值
        return super.getDelayLevel();
    }

    /**
     * 评估 SpEL 条件表达式
     *
     * @param condition SpEL 条件表达式
     * @param message   消息对象
     * @return true 表示条件满足，false 表示条件不满足
     */
    private boolean evaluateCondition(String condition, T message) {
        try {
            // 创建 SpEL 上下文
            StandardEvaluationContext context = new StandardEvaluationContext();
            context.setVariable("message", message);
            context.setVariable("msg", message);

            // 解析并计算表达式
            Expression expression = expressionParser.parseExpression(condition);
            Boolean result = expression.getValue(context, Boolean.class);

            if (result == null) {
                log.warn("条件表达式 {} 返回 null，默认跳过该消息", condition);
                return false;
            }

            return result;
        } catch (Exception e) {
            log.error("解析条件表达式失败: {}, 错误: {}", condition, e.getMessage());
            // 表达式解析失败时，默认跳过该消息
            return false;
        }
    }

    /**
     * 将秒数转换为延迟等级
     * 延迟等级对应关系：1=1s, 2=5s, 3=10s, 4=30s, 5=1m, 6=2m, 7=3m, 8=4m, 9=5m,
     * 10=6m, 11=7m, 12=8m, 13=9m, 14=10m, 15=20m, 16=30m, 17=1h, 18=2h
     */
    private int convertSecondsToDelayLevel(int seconds) {
        if (seconds <= 1) return 1;
        if (seconds <= 5) return 2;
        if (seconds <= 10) return 3;
        if (seconds <= 30) return 4;
        if (seconds <= 60) return 5;
        if (seconds <= 120) return 6;
        if (seconds <= 180) return 7;
        if (seconds <= 240) return 8;
        if (seconds <= 300) return 9;
        if (seconds <= 360) return 10;
        if (seconds <= 420) return 11;
        if (seconds <= 480) return 12;
        if (seconds <= 540) return 13;
        if (seconds <= 600) return 14;
        if (seconds <= 1200) return 15;
        if (seconds <= 1800) return 16;
        if (seconds <= 3600) return 17;
        return 18; // 2小时
    }
}
