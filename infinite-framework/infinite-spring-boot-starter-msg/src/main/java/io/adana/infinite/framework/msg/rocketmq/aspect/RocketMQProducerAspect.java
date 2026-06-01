package io.adana.infinite.framework.msg.rocketmq.aspect;

import io.adana.infinite.framework.msg.rocketmq.annotation.RocketMQSend;
import io.adana.infinite.framework.msg.rocketmq.core.ExceptionPolicy;
import io.adana.infinite.framework.msg.rocketmq.core.RocketMQOperations;
import io.adana.infinite.framework.msg.rocketmq.core.RocketMQSendRequest;
import io.adana.infinite.framework.msg.rocketmq.core.SendMode;
import io.adana.infinite.framework.msg.rocketmq.core.SendTiming;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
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
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Aspect
@Component
public class RocketMQProducerAspect implements BeanFactoryAware {

    private final RocketMQOperations rocketMQOperations;
    private final ExpressionParser expressionParser = new SpelExpressionParser();
    private final ParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();
    private final Map<String, Expression> expressionCache = new ConcurrentHashMap<>();
    private BeanFactory beanFactory;

    public RocketMQProducerAspect(RocketMQOperations rocketMQOperations) {
        this.rocketMQOperations = rocketMQOperations;
    }

    @Override
    public void setBeanFactory(BeanFactory beanFactory) {
        this.beanFactory = beanFactory;
    }

    @Around("@annotation(send)")
    public Object handleProducer(ProceedingJoinPoint joinPoint, RocketMQSend send) throws Throwable {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        EvaluationData before = EvaluationData.before(method, joinPoint.getArgs(),
                parameterNameDiscoverer.getParameterNames(method), beanFactory);

        // 检查条件过滤
        if (StringUtils.hasText(send.condition()) && !Boolean.TRUE.equals(evaluate(send.condition(), before, Boolean.class))) {
            log.debug("RocketMQ message sending skipped due to condition: method={}", method.getName());
            return joinPoint.proceed();
        }

        // 执行业务方法
        Object result = joinPoint.proceed();
        EvaluationData after = before.withResult(result);
        
        // 构建发送请求
        RocketMQSendRequest request = buildRequest(send, after);
        
        // 根据时机执行发送
        long startTime = System.currentTimeMillis();
        Object sendResult = executeByTiming(send, request);
        long elapsed = System.currentTimeMillis() - startTime;
        
        // 记录发送结果(仅同步模式)
        if (send.mode() == SendMode.SYNC || send.mode() == SendMode.ORDERLY || 
            send.mode() == SendMode.DELAY || send.mode() == SendMode.TRANSACTION) {
            log.debug("RocketMQ message sent successfully: topic={}, tag={}, mode={}, elapsed={}ms", 
                    request.getTopic(), request.getTag(), send.mode(), elapsed);
        }
        
        return send.returnResult() ? sendResult : result;
    }

    private Object executeByTiming(RocketMQSend send, RocketMQSendRequest request) {
        if (send.timing() == SendTiming.AFTER_COMMIT && TransactionSynchronizationManager.isSynchronizationActive()) {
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

    private Object executeSend(RocketMQSendRequest request, ExceptionPolicy exceptionPolicy) {
        try {
            return rocketMQOperations.send(request);
        } catch (RuntimeException e) {
            if (exceptionPolicy == ExceptionPolicy.LOG) {
                log.error("RocketMQ send failed, topic={}, mode={}", request.getTopic(), request.getMode(), e);
                return null;
            }
            if (exceptionPolicy == ExceptionPolicy.IGNORE) {
                return null;
            }
            throw e;
        }
    }

    private RocketMQSendRequest buildRequest(RocketMQSend send, EvaluationData data) {
        Object payload = evaluate(send.payload(), data, Object.class);
        SendMode mode = send.mode();
        List<?> payloads = null;
        if (mode == SendMode.BATCH) {
            if (!(payload instanceof List<?> list)) {
                throw new IllegalArgumentException("@RocketMQSend batch mode requires payload expression to return List");
            }
            payloads = list;
            payload = null;
        }

        return RocketMQSendRequest.builder()
                .mode(mode)
                .topic(evaluateText(send.topic(), data))
                .tag(evaluateText(send.tag(), data))
                .payload(payload)
                .payloads(payloads)
                .key(evaluateText(send.key(), data))
                .shardingKey(evaluateText(send.shardingKey(), data))
                .delayLevel(send.delayLevel())
                .timeout(Duration.ofMillis(send.timeout()))
                .batchSize(send.batchSize())
                .callback(resolveCallback(send.callbackBean()))
                .transactionArg(resolveTransactionArg(send, data))
                .build();
    }

    private Object resolveTransactionArg(RocketMQSend send, EvaluationData data) {
        if (send.mode() != SendMode.TRANSACTION) {
            return null;
        }
        if (StringUtils.hasText(send.transactionArg())) {
            return evaluate(send.transactionArg(), data, Object.class);
        }
        return data.result();
    }

    private SendCallback resolveCallback(String callbackBean) {
        if (!StringUtils.hasText(callbackBean)) {
            return null;
        }
        return beanFactory.getBean(callbackBean, SendCallback.class);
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
