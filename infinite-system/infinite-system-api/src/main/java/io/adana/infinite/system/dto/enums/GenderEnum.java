package io.adana.infinite.system.dto.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;

/**
 * 性别枚举
 * <p>
 * 用于 API 层的性别参数限制
 * </p>
 */
@Schema(description = "性别枚举")
public enum GenderEnum {

    @Schema(description = "男")
    MALE(0, "男"),

    @Schema(description = "女")
    FEMALE(1, "女"),

    @Schema(description = "未知")
    UNKNOWN(2, "未知");

    private final int code;
    @Getter
    private final String description;

    GenderEnum(int code, String description) {
        this.code = code;
        this.description = description;
    }

    @JsonValue
    public int getCode() {
        return code;
    }

    /**
     * JSON 反序列化时支持多种格式：
     * - 数字：0, 1, 2
     * - 字符串：MALE, FEMALE, UNKNOWN
     */
    @JsonCreator
    public static GenderEnum fromValue(Object value) {
        switch (value) {
            case null -> {
                return UNKNOWN;
            }
            case Number number -> {
                return fromCode(number.intValue());
            }
            case String s -> {
                String strValue = s.toUpperCase();
                try {
                    return valueOf(strValue);
                } catch (IllegalArgumentException e) {
                    // 尝试按数字解析
                    try {
                        return fromCode(Integer.parseInt(strValue));
                    } catch (NumberFormatException ex) {
                        return UNKNOWN;
                    }
                }
            }
            default -> {
            }
        }
        return UNKNOWN;
    }

    public static GenderEnum fromCode(int code) {
        for (GenderEnum gender : values()) {
            if (gender.code == code) {
                return gender;
            }
        }
        return UNKNOWN;
    }

    @Override
    public String toString() {
        return "Gender{" +
                "code=" + code +
                ", description='" + description + '\'' +
                '}';
    }
}
