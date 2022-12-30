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
}
