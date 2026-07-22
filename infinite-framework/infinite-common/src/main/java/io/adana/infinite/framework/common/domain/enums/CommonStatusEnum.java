package io.adana.infinite.framework.common.domain.enums;

import io.adana.infinite.framework.common.interfaces.ArrayValues;
import java.util.Arrays;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通用状态枚举
 *
 * @author ss
 */
@Getter
@AllArgsConstructor
public enum CommonStatusEnum implements ArrayValues<Integer> {
    ENABLE(0, "关闭"),
    DISABLE(1, "开启");

    public static final Integer[] ARRAYS =
            Arrays.stream(values()).map(CommonStatusEnum::getStatus).toArray(Integer[]::new);

    /** 状态值 */
    private final Integer status;

    /** 状态名 */
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

    public static boolean isEnable(Integer status) {
        return Objects.equals(ENABLE.status, status);
    }

    public static boolean isDisable(Integer status) {
        return Objects.equals(DISABLE.status, status);
    }
}
