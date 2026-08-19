package io.adana.infinite.infrabase.api.domain.enums;

import java.util.Arrays;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 社交平台类型枚举
 *
 * <p>type 值与前端约定，新增平台只需追加枚举。
 *
 * @author stanley
 */
@Getter
@AllArgsConstructor
public enum SocialTypeEnum {
    GITHUB(10, "GITHUB"),
    GOOGLE(20, "GOOGLE"),
    DINGTALK(30, "DINGTALK"),
    LARK(40, "LARK");

    private final Integer type;
    private final String source;

    public static SocialTypeEnum valueOfType(Integer type) {
        return Arrays.stream(values())
                .filter(e -> e.getType().equals(type))
                .findFirst()
                .orElse(null);
    }
}
