package io.adana.infinite.framework.lock.domain.constant;

/**
 * @author sakura
 * @description: constant class of distributed-lock.
 * @datetime 2023-03-14 15:50
 * @version: 1.0
 */
public class DistributedLockConstant {

    /**
     * property's prefix name.
     */
    public static final String CONFIG_LOCK_PREFIX = "infinite.distributed.lock";


    public static final String DEFAULT_LOCK_PREFIX = "INFINITE_DISTRIBUTED_LOCK";

    /**
     * the flag indicates the result is success.
     */
    public static final String FLAG_LOCK_SUCCESS = "ok";

    /**
     * zk's node file's name
     */
    public static final String ZOOKEEPER_LOCK_NODE_PATH = "/lock";

    /**
     * etcd's lock path prefix
     */
    public static final String ETCD_LOCK_PATH_PREFIX = "/infinite/locks/";

    /**
     * Etcd lock service implementation class name
     */
    public static final String ETCD_LOCK_SERVICE = "io.adana.infinite.framework.lock.service.EtcdLockServiceImpl";

    private DistributedLockConstant() {
        // do nothing
    }
}
