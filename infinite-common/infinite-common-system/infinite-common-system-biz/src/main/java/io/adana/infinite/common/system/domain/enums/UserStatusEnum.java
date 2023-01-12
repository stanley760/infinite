package io.adana.infinite.common.system.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

/**
 * @author sakura
 */

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum UserStatusEnum {

    /**
     * 无效用户
     */
    DISABLED(0, "无效"),
    /**
     * 有效用户
     */
    ENABLED(1, "有效"),

    /**
     * 用户已锁定
     */
    LOCKED(2, "锁定");

    private int code;

    private String data;

    public static UserStatusEnum getValue(String code) {
        UserStatusEnum[] values = UserStatusEnum.values();
        for (UserStatusEnum status : values) {
            if (Objects.equals(status.code, code)) {
                return status;
            }
        }
        return null;
    }

}
