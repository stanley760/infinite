package io.adana.infinite.framework.msg.rocketmq.core;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.LocalTransactionState;
import org.apache.rocketmq.client.producer.TransactionListener;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.common.message.MessageExt;

@Slf4j
public class RocketMQTransactionListenerAdapter implements TransactionListener {

    private final List<RocketMQLocalTransactionExecutor> executors;

    public RocketMQTransactionListenerAdapter(List<RocketMQLocalTransactionExecutor> executors) {
        this.executors = executors;
    }

    @Override
    public LocalTransactionState executeLocalTransaction(Message message, Object arg) {
        RocketMQLocalTransactionExecutor executor = resolveExecutor(arg);
        try {
            return executor.execute(message, arg);
        } catch (Exception e) {
            log.error(
                    "RocketMQ local transaction execute failed, topic={}, keys={}",
                    message.getTopic(),
                    message.getKeys(),
                    e);
            return LocalTransactionState.ROLLBACK_MESSAGE;
        }
    }

    @Override
    public LocalTransactionState checkLocalTransaction(MessageExt message) {
        for (RocketMQLocalTransactionExecutor executor : executors) {
            LocalTransactionState state = executor.check(message);
            if (state != LocalTransactionState.UNKNOW) {
                return state;
            }
        }
        return LocalTransactionState.UNKNOW;
    }

    private RocketMQLocalTransactionExecutor resolveExecutor(Object arg) {
        if (arg instanceof RocketMQLocalTransactionExecutor executor) {
            return executor;
        }
        if (executors.size() == 1) {
            return executors.get(0);
        }
        throw new IllegalStateException(
                "transaction message requires transactionArg to be RocketMQLocalTransactionExecutor when multiple executors exist");
    }
}
