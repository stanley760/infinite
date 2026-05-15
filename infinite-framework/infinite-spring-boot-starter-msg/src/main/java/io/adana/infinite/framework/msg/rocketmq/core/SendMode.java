package io.adana.infinite.framework.msg.rocketmq.core;

public enum SendMode {
    SYNC,
    ASYNC,
    ONEWAY,
    ORDERLY,
    ORDERLY_ASYNC,
    DELAY,
    BATCH,
    TRANSACTION
}
