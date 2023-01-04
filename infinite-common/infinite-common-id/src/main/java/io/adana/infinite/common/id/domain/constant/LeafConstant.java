package io.adana.infinite.common.id.domain.constant;

/**
 * @author sakura
 * @description:
 * @datetime 2022-12-28 9:21
 * @version: 1.0
 */
public class LeafConstant {

    private LeafConstant() {
        // do nothing.
    }

    /**
     * the default value of offset.
     */
    public static final Long DEFAULT_OFFSET = 5L;


    public static final String LEAF_PROPERTY_PREFIX_NAME = "leaf";

    public static final String LEAF_NAME = "leaf.name";

    public static final String LEAF_SNOWFLAKE_ENABLE = "leaf.snowflake.enable";

    public static final String LEAF_SNOWFLAKE_PORT = "leaf.snowflake.port";

    public static final String LEAF_SNOWFLAKE_ZK_ADDRESS = "leaf.snowflake.zk.address";

    public static final String LEAF_SEGMENT_ENABLE = "leaf.segment.enable";

    public static final String LEAF_SEGMENT_URL = "leaf.jdbc.url";

    public static final String LEAF_SEGMENT_USERNAME = "leaf.jdbc.username";

    public static final String LEAF_SEGMENT_PASSWORD = "leaf.jdbc.password";
}
