package io.adana.infinite.framework.common.infrabase.social.enums;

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
    GITEE(10, "GITEE"),
    DINGTALK(20, "DINGTALK"),
    WECHAT_ENTERPRISE(30, "WECHAT_ENTERPRISE"),
    WECHAT_MP(31, "WECHAT_MP"),
    WECHAT_OPEN(32, "WECHAT_OPEN"),
    WECHAT_MINI_PROGRAM(34, "WECHAT_MINI_PROGRAM"),
    ALIPAY_MINI_PROGRAM(40, "ALIPAY");

    private final Integer type;
    private final String source;

    public static SocialTypeEnum valueOfType(Integer type) {
        return Arrays.stream(values())
                .filter(e -> e.getType().equals(type))
                .findFirst()
                .orElse(null);
    }
}
