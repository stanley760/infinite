package io.adana.infinite.framework.msg.rocketmq.template;

import org.apache.rocketmq.client.producer.LocalTransactionState;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/01/03 13:31
 **/
public interface TransactionSendResultCallback<T> {
    /**
     * 执行本地事务
     */
    LocalTransactionState executeLocalTransaction(T message);

    /**
     * 检查事务状态
     */
    LocalTransactionState checkLocalTransaction();
}
