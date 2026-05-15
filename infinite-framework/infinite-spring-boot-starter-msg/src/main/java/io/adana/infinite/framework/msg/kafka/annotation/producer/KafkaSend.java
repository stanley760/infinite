package io.adana.infinite.framework.msg.kafka.annotation.producer;

import io.adana.infinite.framework.msg.kafka.core.KafkaExceptionPolicy;
import io.adana.infinite.framework.msg.kafka.core.KafkaSendMode;
import io.adana.infinite.framework.msg.kafka.core.KafkaSendTiming;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author stanley
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface KafkaSend {

    String topic();

    KafkaSendMode mode() default KafkaSendMode.SYNC;

    String payload() default "#p0";

    String key() default "";

    String partition() default "";

    String condition() default "";

    long timeout() default 3000;

    String callbackBean() default "";

    boolean returnResult() default false;

    KafkaSendTiming timing() default KafkaSendTiming.AFTER_RETURNING;

    KafkaExceptionPolicy exceptionPolicy() default KafkaExceptionPolicy.THROW;
}
