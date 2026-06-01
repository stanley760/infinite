package io.adana.infinite.framework.msg.kafka.aspect;

import io.adana.infinite.framework.msg.kafka.annotation.KafkaSend;
import io.adana.infinite.framework.msg.kafka.core.KafkaExceptionPolicy;
import io.adana.infinite.framework.msg.kafka.core.KafkaOperations;
import io.adana.infinite.framework.msg.kafka.core.KafkaSendMode;
import io.adana.infinite.framework.msg.kafka.core.KafkaSendRequest;
import io.adana.infinite.framework.msg.kafka.core.KafkaSendTiming;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.context.expression.BeanFactoryResolver;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.kafka.support.SendResult;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
/**
 * @author stanley
 */
@Slf4j
@Aspect
public class KafkaProducerAspect implements BeanFactoryAware {

    private final KafkaOperations kafkaOperations;
    private final ExpressionParser expressionParser = new SpelExpressionParser();
    private final ParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();
    private final Map<String, Expression> expressionCache = new ConcurrentHashMap<>();
    private BeanFactory beanFactory;

    public KafkaProducerAspect(KafkaOperations kafkaOperations) {
        this.kafkaOperations = kafkaOperations;
    }

    @Override
    public void setBeanFactory(BeanFactory beanFactory) {
        this.beanFactory = beanFactory;
    }

    @Around("@annotation(send)")
    public Object handleProducer(ProceedingJoinPoint joinPoint, KafkaSend send) throws Throwable {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        EvaluationData before = EvaluationData.before(method, joinPoint.getArgs(),
                parameterNameDiscoverer.getParameterNames(method), beanFactory);

        // 检查条件过滤
        if (StringUtils.hasText(send.condition()) && !Boolean.TRUE.equals(evaluate(send.condition(), before, Boolean.class))) {
            log.debug("Kafka message sending skipped due to condition: method={}", method.getName());
            return joinPoint.proceed();
        }

        // 执行业务方法
        Object result = joinPoint.proceed();
        EvaluationData after = before.withResult(result);
        
        // 构建发送请求
        KafkaSendRequest request = buildRequest(send, after);
        
        // 根据时机执行发送
        long startTime = System.currentTimeMillis();
        Object sendResult = executeByTiming(send, request);
        long elapsed = System.currentTimeMillis() - startTime;
        
        // 记录发送结果
        if (send.mode() == KafkaSendMode.SYNC || send.mode() == KafkaSendMode.TRANSACTIONAL) {
            log.debug("Kafka message sent successfully: topic={}, mode={}, elapsed={}ms", 
                    request.getTopic(), send.mode(), elapsed);
        }
        
        return send.returnResult() ? sendResult : result;
    }

    private Object executeByTiming(KafkaSend send, KafkaSendRequest request) {
        if (send.timing() == KafkaSendTiming.AFTER_COMMIT && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    executeSend(request, send.exceptionPolicy());
                }
            });
            return null;
        }
        return executeSend(request, send.exceptionPolicy());
    }

    private Object executeSend(KafkaSendRequest request, KafkaExceptionPolicy exceptionPolicy) {
        try {
            return kafkaOperations.send(request);
        } catch (RuntimeException e) {
            if (exceptionPolicy == KafkaExceptionPolicy.LOG) {
                log.error("Kafka send failed, topic={}, mode={}", request.getTopic(), request.getMode(), e);
                return null;
            }
            if (exceptionPolicy == KafkaExceptionPolicy.IGNORE) {
                return null;
            }
            throw e;
        }
    }

    private KafkaSendRequest buildRequest(KafkaSend send, EvaluationData data) {
        Object payload = evaluate(send.payload(), data, Object.class);
        List<?> payloads = null;
        if (send.mode() == KafkaSendMode.BATCH) {
            if (!(payload instanceof List<?> list)) {
                throw new IllegalArgumentException("@KafkaSend batch mode requires payload expression to return List");
            }
            payloads = list;
            payload = null;
        }

        return KafkaSendRequest.builder()
                .mode(send.mode())
                .topic(evaluateText(send.topic(), data))
                .key(evaluateText(send.key(), data))
                .partition(evaluateInteger(send.partition(), data))
                .payload(payload)
                .payloads(payloads)
                .timeout(Duration.ofMillis(send.timeout()))
                .callback(resolveCallback(send.callbackBean()))
                .transactionalId(evaluateText(send.transactionalId(), data))
                .build();
    }

    @SuppressWarnings("unchecked")
    private BiConsumer<SendResult<String, Object>, Throwable> resolveCallback(String callbackBean) {
        if (!StringUtils.hasText(callbackBean)) {
            return null;
        }
        return beanFactory.getBean(callbackBean, BiConsumer.class);
    }

    private Integer evaluateInteger(String expression, EvaluationData data) {
        if (!StringUtils.hasText(expression)) {
            return null;
        }
        Object value = evaluate(expression, data, Object.class);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        return Integer.valueOf(value.toString());
    }

    private String evaluateText(String expression, EvaluationData data) {
        if (!StringUtils.hasText(expression)) {
            return "";
        }
        Object value = evaluate(expression, data, Object.class);
        return value == null ? "" : value.toString();
    }

    private <T> T evaluate(String expression, EvaluationData data, Class<T> type) {
        if (!StringUtils.hasText(expression)) {
            return null;
        }
        if (!isExpression(expression)) {
            return type.cast(expression);
        }
        Expression parsed = expressionCache.computeIfAbsent(expression, expressionParser::parseExpression);
        return parsed.getValue(data.context(), type);
    }

    private boolean isExpression(String expression) {
        return expression.contains("#") || expression.contains("@") || expression.contains("T(");
    }

    private record EvaluationData(StandardEvaluationContext context, Object result) {

        static EvaluationData before(Method method, Object[] args, String[] parameterNames, BeanFactory beanFactory) {
            StandardEvaluationContext context = new StandardEvaluationContext();
            context.setBeanResolver(new BeanFactoryResolver(beanFactory));
            if (args != null) {
                for (int i = 0; i < args.length; i++) {
                    context.setVariable("p" + i, args[i]);
                    context.setVariable("a" + i, args[i]);
                    if (parameterNames != null && i < parameterNames.length) {
                        context.setVariable(parameterNames[i], args[i]);
                    }
                }
            }
            context.setVariable("method", method);
            return new EvaluationData(context, null);
        }

        EvaluationData withResult(Object result) {
            context.setVariable("result", result);
            return new EvaluationData(context, result);
        }
    }
}
