package io.adana.infinite.framework.msg.rocketmq.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.adana.infinite.framework.common.domain.consts.TraceConstants;
import io.adana.infinite.framework.common.utils.TraceUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.listener.*;
import org.apache.rocketmq.common.message.MessageExt;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.context.expression.BeanFactoryResolver;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.util.StringUtils;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public class MethodRocketMQMessageListener implements MessageListenerConcurrently, MessageListenerOrderly {

    private final RocketMQConsumerEndpoint endpoint;
    private final ObjectMapper objectMapper;
    private final BeanFactory beanFactory;
    private final ExpressionParser expressionParser = new SpelExpressionParser();
    private final Map<String, Expression> expressionCache = new ConcurrentHashMap<>();

    public MethodRocketMQMessageListener(RocketMQConsumerEndpoint endpoint,
                                         ObjectMapper objectMapper,
                                         BeanFactory beanFactory) {
        this.endpoint = endpoint;
        this.objectMapper = objectMapper;
        this.beanFactory = beanFactory;
    }

    @Override
    public ConsumeConcurrentlyStatus consumeMessage(List<MessageExt> messages, ConsumeConcurrentlyContext context) {
        for (MessageExt message : messages) {
            try {
                dispatch(message);
            } catch (Exception e) {
                log.error("RocketMQ consume failed, topic={}, msgId={}", message.getTopic(), message.getMsgId(), e);
                return ConsumeConcurrentlyStatus.RECONSUME_LATER;
            }
        }
        return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
    }

    @Override
    public ConsumeOrderlyStatus consumeMessage(List<MessageExt> messages, ConsumeOrderlyContext context) {
        for (MessageExt message : messages) {
            try {
                dispatch(message);
            } catch (Exception e) {
                log.error("RocketMQ orderly consume failed, topic={}, msgId={}", message.getTopic(), message.getMsgId(), e);
                return ConsumeOrderlyStatus.SUSPEND_CURRENT_QUEUE_A_MOMENT;
            }
        }
        return ConsumeOrderlyStatus.SUCCESS;
    }

    private void dispatch(MessageExt messageExt) throws Exception {
        String traceId = messageExt.getUserProperty(TraceConstants.TRACE_ID);
        if (!StringUtils.hasText(traceId)) {
            traceId = TraceUtils.getTraceId();
        }
        TraceUtils.putMdc(traceId);

        try {
            Object payload = objectMapper.readValue(messageExt.getBody(), endpoint.getPayloadType());
            boolean matched = false;
            for (RocketMQConsumerEndpoint.HandlerMethod handler : endpoint.getHandlers()) {
                if (!handler.getPayloadType().isAssignableFrom(payload.getClass())) {
                    continue;
                }
                if (StringUtils.hasText(handler.getCondition()) && !matches(handler.getCondition(), payload, messageExt)) {
                    continue;
                }
                matched = true;
                invoke(handler, payload);
            }
            if (!matched) {
                log.debug("RocketMQ message has no matched handler, topic={}, msgId={}", messageExt.getTopic(), messageExt.getMsgId());
            }
        } finally {
            TraceUtils.clearMdc();
        }

    }

    private void invoke(RocketMQConsumerEndpoint.HandlerMethod handler, Object payload) throws Exception {
        try {
            handler.getMethod().invoke(endpoint.getBean(), payload);
        } catch (InvocationTargetException e) {
            Throwable target = e.getTargetException();
            if (handler.isThrowException()) {
                if (target instanceof Exception exception) {
                    throw exception;
                }
                throw new RuntimeException(target);
            }
            log.error("RocketMQ handler failed but configured as ack, bean={}, method={}",
                    endpoint.getBeanName(), handler.getMethod().getName(), target);
        }
    }

    private boolean matches(String condition, Object payload, MessageExt messageExt) {
        StandardEvaluationContext context = new StandardEvaluationContext();
        context.setBeanResolver(new BeanFactoryResolver(beanFactory));
        context.setVariable("message", payload);
        context.setVariable("payload", payload);
        context.setVariable("raw", messageExt);
        Boolean result = expressionCache.computeIfAbsent(condition, expressionParser::parseExpression)
                .getValue(context, Boolean.class);
        return Boolean.TRUE.equals(result);
    }
}
