package io.adana.infinite.framework.msg.kafka.annotation.consumer;

import org.springframework.stereotype.Component;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
/**
 * @author stanley
 * @version v1.0
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Component
public @interface KafkaConsumer {

    String[] topics();

    String consumerGroup();

    int concurrency() default 1;

    boolean autoStartup() default true;

    boolean ackOnNoMatchedHandler() default true;
}
