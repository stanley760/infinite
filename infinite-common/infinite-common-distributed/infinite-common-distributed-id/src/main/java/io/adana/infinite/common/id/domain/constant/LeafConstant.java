package io.adana.infinite.common.id.domain.constant;

/**
 * @author sakura
 * @description:
 * @datetime 2022-12-28 9:21
 * @version: 1.0
 */
public class LeafConstant {

    /**
     * the default value of offset.
     */
    public static final Long DEFAULT_OFFSET = 5L;
    public static final String LEAF_PROPERTY_PREFIX_NAME = "leaf";
    public static final String LEAF_FOREVER_PATH_PREFIX = "/snowflake/";
    public static final String FOREVER_PATH = "forever";
    public static final String LEAF_SYSTEM_TMP_DIR = System.getProperty("java.io.tmpdir");
    public static final String LEAF_WORKER_ID_DIR = "/leafconf/{ip}/{port}/workerId.properties";
    public static final String LEAF_SEGMENT_ENABLE = "leaf.segment.enable";
    public static final String LEAF_SEGMENT_URL = "leaf.jdbc.url";
    public static final String LEAF_SEGMENT_USERNAME = "leaf.jdbc.username";
    public static final String LEAF_SEGMENT_PASSWORD = "leaf.jdbc.password";

    private LeafConstant() {
        // do nothing.
    }
}
