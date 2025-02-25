package io.adana.infinite.framework.id.enums;

/**
 * @author sakura
 * @description: id生成模式
 * @datetime 2023-01-03 14:57
 * @version: 1.0
 */

public enum DistributedIdModel {
    /**
     * 分段批量(基于leaf)
     */
    SEGMENT("segment"),
    /**
     * Snowflake算法(美团leaf)
     */
    SNOWFLAKE("snowflake");


    private String name;

    private DistributedIdModel(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
