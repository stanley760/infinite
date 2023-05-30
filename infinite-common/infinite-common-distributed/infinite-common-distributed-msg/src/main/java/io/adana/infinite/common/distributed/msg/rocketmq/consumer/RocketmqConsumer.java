package io.adana.infinite.common.distributed.msg.rocketmq.consumer;

import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * message's consumer.
 *
 * @param <T> data's type
 */
@Component
public class RocketmqConsumer<T> implements RocketMQListener<T> {
    @Override
    public void onMessage(T o) {

    }
}
