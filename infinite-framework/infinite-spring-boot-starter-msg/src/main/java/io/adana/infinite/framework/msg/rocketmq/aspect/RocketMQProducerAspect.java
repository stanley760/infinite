package io.adana.infinite.framework.msg.rocketmq.aspect;

import io.adana.infinite.framework.msg.rocketmq.annotation.producer.*;
import io.adana.infinite.framework.msg.rocketmq.domain.BaseMQMessage;
import io.adana.infinite.framework.msg.rocketmq.strategy.MessageProducerStrategy;
import io.adana.infinite.framework.msg.rocketmq.template.RocketMQRestTemplate;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.List;

/**
 * RocketMQ生产者AOP切面
 * <p>
 * 拦截所有带有生产者注解的方法，自动处理消息发送逻辑。
 * 支持所有类型的生产者注解：同步、异步、延迟、单向、顺序、事务、批量。
 * </p>
 *
 * <p>核心功能：</p>
 * <ul>
 *   <li>注解识别：识别方法上的生产者注解</li>
 *   <li>SpEL解析：支持动态计算topic、tag、condition等</li>
 *   <li>参数转换：将方法参数转换为BaseMQMessage对象</li>
 *   <li>策略调用：根据注解类型选择对应的发送策略</li>
 *   <li>异常处理：根据exceptionStrategy处理异常</li>
 *   <li>日志记录：记录发送成功/失败日志</li>
 * </ul>
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 */
@Slf4j
@Aspect
@Component
@ConditionalOnProperty(
        prefix = "rocketmq.enhance.annotation",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class RocketMQProducerAspect {

    private final ExpressionParser parser = new SpelExpressionParser();
    @Autowired
    private RocketMQRestTemplate rocketMQRestTemplate;
    @Autowired
    private List<MessageProducerStrategy> strategies;

    /**
     * 拦截所有生产者注解的方法
     */
    @Around(
            "@annotation(io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducer) || " +
                    "@annotation(io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducerAsync) || " +
                    "@annotation(io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducerDelay) || " +
                    "@annotation(io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducerOneWay) || " +
                    "@annotation(io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducerOrderly) || " +
                    "@annotation(io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducerTransaction) || " +
                    "@annotation(io.adana.infinite.framework.msg.rocketmq.annotation.producer.RocketMQProducerBatch)"
    )
    public Object handleProducer(ProceedingJoinPoint joinPoint) throws Throwable {
        // 获取方法签名
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        // 获取方法参数
        Object[] args = joinPoint.getArgs();
        String[] parameterNames = signature.getParameterNames();

        // 查找生产者注解
        Annotation producerAnnotation = findProducerAnnotation(method);
        if (producerAnnotation == null) {
            return joinPoint.proceed();
        }

        try {
            // 1. 解析SpEL表达式获取topic和tag
            String topic = parseExpression(producerAnnotation, "topic", args, parameterNames);
            String tag = parseExpression(producerAnnotation, "tag", args, parameterNames);

            // 2. 检查条件表达式
            String condition = getAnnotationValue(producerAnnotation, "condition", String.class);
            if (condition != null && !condition.isEmpty()) {
                boolean conditionResult = evaluateCondition(condition, args, parameterNames);
                if (!conditionResult) {
                    log.debug("条件表达式不满足，跳过消息发送: {}", condition);
                    return joinPoint.proceed();
                }
            }

            // 3. 执行原方法
            Object result = joinPoint.proceed();

            // 4. 转换参数为消息对象
            BaseMQMessage message = convertToMessage(args);

            if (message == null) {
                log.warn("无法转换方法参数为BaseMQMessage，跳过消息发送");
                return result;
            }

            // 5. 查找并调用对应的发送策略
            MessageProducerStrategy strategy = findStrategy(producerAnnotation);
            if (strategy == null) {
                log.error("未找到对应的消息发送策略: {}", producerAnnotation.annotationType());
                return result;
            }

            // 6. 发送消息
            Object sendResult = strategy.send(rocketMQRestTemplate, topic, tag, message, method.getAnnotations());

            // 7. 根据配置决定返回原方法结果还是发送结果
            Boolean returnResult = getAnnotationValue(producerAnnotation, "returnResult", Boolean.class);
            if (Boolean.TRUE.equals(returnResult)) {
                return sendResult != null ? sendResult : result;
            }

            return result;

        } catch (Exception e) {
            // 8. 异常处理
            ExceptionStrategy strategy = getExceptionStrategy(producerAnnotation);
            handleException(e, strategy);
            if (strategy == ExceptionStrategy.THROW) {
                throw e;
            }
            return null;
        }
    }

    /**
     * 查找方法上的生产者注解
     */
    private Annotation findProducerAnnotation(Method method) {
        Annotation[] annotations = method.getAnnotations();
        for (Annotation annotation : annotations) {
            if (isProducerAnnotation(annotation)) {
                return annotation;
            }
        }
        return null;
    }

    /**
     * 判断是否是生产者注解
     */
    private boolean isProducerAnnotation(Annotation annotation) {
        return annotation instanceof RocketMQProducer ||
                annotation instanceof RocketMQProducerAsync ||
                annotation instanceof RocketMQProducerDelay ||
                annotation instanceof RocketMQProducerOneWay ||
                annotation instanceof RocketMQProducerOrderly ||
                annotation instanceof RocketMQProducerTransaction ||
                annotation instanceof RocketMQProducerBatch;
    }

    /**
     * 查找对应的发送策略
     */
    private MessageProducerStrategy findStrategy(Annotation annotation) {
        for (MessageProducerStrategy strategy : strategies) {
            if (strategy.supports(annotation)) {
                return strategy;
            }
        }
        return null;
    }

    /**
     * 解析SpEL表达式
     */
    private String parseExpression(Annotation annotation, String attribute, Object[] args, String[] parameterNames) {
        String expression = getAnnotationValue(annotation, attribute, String.class);
        if (expression == null || expression.isEmpty()) {
            return "";
        }

        // 如果不是SpEL表达式（不包含#和@），直接返回
        if (!expression.contains("#") && !expression.contains("@")) {
            return expression;
        }

        // 解析SpEL表达式
        EvaluationContext context = createEvaluationContext(args, parameterNames);
        Expression exp = parser.parseExpression(expression);
        Object value = exp.getValue(context);
        return value != null ? value.toString() : "";
    }

    /**
     * 评估条件表达式
     */
    private boolean evaluateCondition(String condition, Object[] args, String[] parameterNames) {
        EvaluationContext context = createEvaluationContext(args, parameterNames);
        Expression exp = parser.parseExpression(condition);
        Object value = exp.getValue(context);
        return Boolean.TRUE.equals(value);
    }

    /**
     * 创建SpEL评估上下文
     */
    private EvaluationContext createEvaluationContext(Object[] args, String[] parameterNames) {
        StandardEvaluationContext context = new StandardEvaluationContext();
        if (args != null && parameterNames != null) {
            for (int i = 0; i < args.length && i < parameterNames.length; i++) {
                context.setVariable(parameterNames[i], args[i]);
                // 同时支持p0, p1, p2...的访问方式
                context.setVariable("p" + i, args[i]);
            }
        }
        return context;
    }

    /**
     * 转换方法参数为消息对象
     */
    private BaseMQMessage convertToMessage(Object[] args) {
        if (args == null || args.length == 0) {
            return null;
        }

        // 如果只有一个参数，直接转换
        if (args.length == 1) {
            Object arg = args[0];
            if (arg instanceof BaseMQMessage) {
                return (BaseMQMessage) arg;
            }
            // TODO: 可以添加更多的转换逻辑，如将普通对象转换为消息对象
            return null;
        }

        // 如果有多个参数，尝试查找第一个BaseMQMessage类型的参数
        for (Object arg : args) {
            if (arg instanceof BaseMQMessage) {
                return (BaseMQMessage) arg;
            }
        }

        return null;
    }

    /**
     * 获取注解属性值（类型安全版本）
     * <p>
     * 使用 type 参数进行类型检查和安全转换，避免 ClassCastException
     * </p>
     *
     * @param annotation 注解对象
     * @param attribute  属性名称
     * @param type       期望的返回类型
     * @param <T>        泛型类型
     * @return 属性值，如果属性不存在或类型不匹配则返回 null
     */
    private <T> T getAnnotationValue(Annotation annotation, String attribute, Class<T> type) {
        try {
            Method method = annotation.annotationType().getDeclaredMethod(attribute);
            Object value = method.invoke(annotation);

            if (value == null) {
                return null;
            }

            // 使用 type.cast() 进行安全的类型转换
            // 如果类型不匹配，会抛出 ClassCastException
            return type.cast(value);
        } catch (NoSuchMethodException e) {
            log.warn("注解 {} 不存在属性 {}", annotation.annotationType().getSimpleName(), attribute);
            return null;
        } catch (ClassCastException e) {
            log.error("注解属性类型不匹配: {}.{} 期望类型: {}, 实际类型: {}",
                    annotation.annotationType().getSimpleName(),
                    attribute,
                    type,
                    e.getMessage());
            return null;
        } catch (Exception e) {
            log.error("获取注解属性值失败: {}.{}", annotation.annotationType().getSimpleName(), attribute, e);
            return null;
        }
    }

    /**
     * 获取异常处理策略
     */
    private ExceptionStrategy getExceptionStrategy(Annotation annotation) {
        try {
            Method method = annotation.annotationType().getDeclaredMethod("exceptionStrategy");
            Object value = method.invoke(annotation);
            return (ExceptionStrategy) value;
        } catch (Exception e) {
            log.error("获取异常处理策略失败", e);
            return ExceptionStrategy.THROW;
        }
    }

    /**
     * 处理异常
     */
    private void handleException(Exception e, ExceptionStrategy strategy) {
        switch (strategy) {
            case THROW:
                // 抛出异常，不做处理
                break;
            case IGNORE:
                // 忽略异常
                break;
            case LOG:
                // 记录日志
                log.error("RocketMQ消息发送失败", e);
                break;
        }
    }

    /**
     * 异常处理策略枚举
     */
    private enum ExceptionStrategy {
        THROW,
        IGNORE,
        LOG
    }
}
