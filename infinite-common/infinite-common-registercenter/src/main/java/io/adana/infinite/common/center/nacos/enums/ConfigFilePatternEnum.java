package io.adana.infinite.common.center.nacos.enums;

import lombok.Getter;

/**
 * @author sakura
 * @date 2022-08-24 22:00
 */

@Getter
public enum ConfigFilePatternEnum {

    /**
     * properties
     */
    PROPERTIES("properties"),
    /**
     * xml
     */
    XML("xml"),
    /**
     * json
     */
    JSON("json"),

    YML("yml"),
    YAML("yaml"),
    TXT("txt");

    private final String val;

    ConfigFilePatternEnum(String val) {
        this.val = val;
    }

    public static ConfigFilePatternEnum of(String val) {
        for (ConfigFilePatternEnum patternEnum : ConfigFilePatternEnum.values()) {
            if (patternEnum.val.equals(val)) {
                return patternEnum;
            }
        }
        return PROPERTIES;
    }
}
