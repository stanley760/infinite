package io.adana.infinite.framework.etcd.constant;

/**
 * @author sakura
 * @description etcd constant
 * @date 2024-02-11
 */
public class EtcdConstant {

    /**
     * etcd configuration prefix
     */
    public static final String INFINITE_ETCD_PREFIX_NAME = "infinite.etcd";

    /**
     * etcd separator for key hierarchy
     */
    public static final String ETCD_KEY_SEPARATOR = "/";

    /**
     * sequence number separator in key name
     */
    public static final String ETCD_SEQUENCE_SEPARATOR = "-";

    private EtcdConstant() {
        // do nothing.
    }
}
