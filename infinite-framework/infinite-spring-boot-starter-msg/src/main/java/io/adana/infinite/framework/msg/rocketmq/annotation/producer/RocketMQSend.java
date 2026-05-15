package io.adana.infinite.framework.msg.rocketmq.annotation.producer;

import io.adana.infinite.framework.msg.rocketmq.core.ExceptionPolicy;
import io.adana.infinite.framework.msg.rocketmq.core.SendMode;
import io.adana.infinite.framework.msg.rocketmq.core.SendTiming;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RocketMQSend {

    String topic();

    String tag() default "";

    SendMode mode() default SendMode.SYNC;

    String payload() default "#p0";

    String key() default "";

    String shardingKey() default "";

    String condition() default "";

    int delayLevel() default 0;

    long timeout() default 3000;

    int batchSize() default 0;

    String callbackBean() default "";

    String transactionArg() default "";

    boolean returnResult() default false;

    SendTiming timing() default SendTiming.AFTER_RETURNING;

    ExceptionPolicy exceptionPolicy() default ExceptionPolicy.THROW;
}
