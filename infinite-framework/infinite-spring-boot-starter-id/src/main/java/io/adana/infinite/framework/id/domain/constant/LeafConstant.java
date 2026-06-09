package io.adana.infinite.framework.id.domain.constant;

/**
 * @author sakura
 * @version 1.0
 * @description:
 * @date 2022-12-28 9:21
 */
public class LeafConstant {

    /**
     * the default value of offset.
     */
    public static final Long DEFAULT_OFFSET = 5L;
    public static final String LEAF_PROPERTY_PREFIX_NAME = "leaf";
    public static final String LEAF_FOREVER_PATH_PREFIX = "/snowflake";
    public static final String FOREVER_PATH = "forever";
    public static final String LEAF_SYSTEM_TMP_DIR = System.getProperty("java.io.tmpdir");
    public static final String LEAF_WORKER_ID_DIR = "/leafconf/{ip}/{port}/workerId.properties";

    /**
     * Default threshold in milliseconds for determining a node is expired.
     * If the node's currentTime has not been updated beyond this threshold,
     * the instance is considered offline and the node can be reclaimed.
     * Default: 30 seconds (30000ms).
     * This should be significantly larger than the heartbeat interval (3s)
     * to avoid false positives during temporary network hiccups.
     */
    public static final long DEFAULT_NODE_EXPIRED_THRESHOLD_MS = 30_000L;
    /**
     * Segment mode constants
     */
    public static final String SEGMENT_MODE_PATH_PREFIX = "/segment";
    public static final String DEFAULT_SEGMENT_STEP = "1000";
    public static final double SEGMENT_THRESHOLD = 0.9; // 90% threshold
    public static final int MAX_BATCH_SIZE = 10000;
    public static final String LEAF_ALLOC_TABLE = "leaf_alloc";
    private static final long WORKER_ID_BITS = 10L;
    /**
     * 最大能够分配的workerId =1023
     */
    public static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);
    private static final long SEQUENCE_BITS = 12L;
    public static final long WORKER_ID_SHIFT = SEQUENCE_BITS;
    public static final long TIMESTAMP_LEFT_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;
    public static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS);

    private LeafConstant() {
        // do nothing.
    }
}
