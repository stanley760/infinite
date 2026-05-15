package io.adana.infinite.framework.msg.rocketmq.core;

import org.apache.rocketmq.client.producer.LocalTransactionState;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.common.message.MessageExt;

public interface RocketMQLocalTransactionExecutor {

    LocalTransactionState execute(Message message, Object arg);

    LocalTransactionState check(MessageExt message);
}
