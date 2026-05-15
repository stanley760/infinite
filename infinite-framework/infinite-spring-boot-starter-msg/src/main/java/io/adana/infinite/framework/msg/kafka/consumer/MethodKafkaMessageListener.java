package io.adana.infinite.framework.msg.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.adana.infinite.framework.common.domain.consts.TraceConstants;
import io.adana.infinite.framework.common.utils.TraceUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.context.expression.BeanFactoryResolver;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.util.StringUtils;

import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public class MethodKafkaMessageListener {

    private final KafkaConsumerEndpoint endpoint;
    private final ObjectMapper objectMapper;
    private final BeanFactory beanFactory;
    private final ExpressionParser expressionParser = new SpelExpressionParser();
    private final Map<String, Expression> expressionCache = new ConcurrentHashMap<>();

    public MethodKafkaMessageListener(KafkaConsumerEndpoint endpoint,
                                      ObjectMapper objectMapper,
                                      BeanFactory beanFactory) {
        this.endpoint = endpoint;
        this.objectMapper = objectMapper;
        this.beanFactory = beanFactory;
    }

    public void onMessage(ConsumerRecord<String, Object> record, Acknowledgment acknowledgment) {
        String traceId = header(record, TraceConstants.TRACE_ID);
        if (!StringUtils.hasText(traceId)) {
            traceId = header(record, TraceConstants.TRACE_ID_HEADER);
        }
        if (!StringUtils.hasText(traceId)) {
            traceId = TraceUtils.getTraceId();
        }
        TraceUtils.putMdc(traceId);

        try {
            Object payload = convertPayload(record.value(), endpoint.getPayloadType());
            boolean matched = false;
            for (KafkaConsumerEndpoint.HandlerMethod handler : endpoint.getHandlers()) {
                if (!handler.getPayloadType().isAssignableFrom(payload.getClass())) {
                    continue;
                }
                if (StringUtils.hasText(handler.getCondition()) && !matches(handler.getCondition(), payload, record)) {
                    continue;
                }
                matched = true;
                invoke(handler, payload);
            }
            if (!matched) {
                log.debug("Kafka message has no matched handler, topic={}, partition={}, offset={}",
                        record.topic(), record.partition(), record.offset());
                if (!endpoint.isAckOnNoMatchedHandler()) {
                    throw new IllegalStateException("Kafka message has no matched handler, topic=" + record.topic());
                }
            }
            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Kafka consume failed, topic={}, partition={}, offset={}",
                    record.topic(), record.partition(), record.offset(), e);
            throw e instanceof RuntimeException runtimeException ? runtimeException : new IllegalStateException(e);
        } finally {
            TraceUtils.clearMdc();
        }
    }

    private Object convertPayload(Object value, Class<?> payloadType) {
        if (value == null) {
            throw new DeserializationException("Kafka record value must not be null", null, false, null);
        }
        if (payloadType.isInstance(value)) {
            return value;
        }
        try {
            if (value instanceof byte[] bytes) {
                return objectMapper.readValue(bytes, payloadType);
            }
            if (value instanceof String text) {
                return objectMapper.readValue(text, payloadType);
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Kafka record value deserialize failed, payloadType=" + payloadType.getName(), e);
        }
        return objectMapper.convertValue(value, payloadType);
    }

    private void invoke(KafkaConsumerEndpoint.HandlerMethod handler, Object payload) throws Exception {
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
            log.error("Kafka handler failed but configured as ack, bean={}, method={}",
                    endpoint.getBeanName(), handler.getMethod().getName(), target);
        }
    }

    private boolean matches(String condition, Object payload, ConsumerRecord<String, Object> record) {
        StandardEvaluationContext context = new StandardEvaluationContext();
        context.setBeanResolver(new BeanFactoryResolver(beanFactory));
        context.setVariable("message", payload);
        context.setVariable("payload", payload);
        context.setVariable("raw", record);
        context.setVariable("key", record.key());
        Boolean result = expressionCache.computeIfAbsent(condition, expressionParser::parseExpression)
                .getValue(context, Boolean.class);
        return Boolean.TRUE.equals(result);
    }

    private String header(ConsumerRecord<String, Object> record, String name) {
        Header header = record.headers().lastHeader(name);
        if (header == null || header.value() == null) {
            return null;
        }
        return new String(header.value(), StandardCharsets.UTF_8);
    }
}
