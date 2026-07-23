package io.adana.infinite.framework.data.permission.util;

import io.adana.infinite.framework.data.permission.annotation.DataPermission;
import io.adana.infinite.framework.data.permission.context.DataPermissionContextHolder;
import java.util.concurrent.Callable;
import lombok.SneakyThrows;

/**
 * 数据权限工具类
 *
 * @author stanley
 */
public class DataPermissionUtils {

    private static DataPermission DATA_PERMISSION_DISABLE;

    @DataPermission(enable = false)
    @SneakyThrows
    private static DataPermission getDisableDataPermission() {
        if (DATA_PERMISSION_DISABLE == null) {
            DATA_PERMISSION_DISABLE =
                    DataPermissionUtils.class
                            .getDeclaredMethod("getDisableDataPermission")
                            .getAnnotation(DataPermission.class);
        }
        return DATA_PERMISSION_DISABLE;
    }

    /**
     * 忽略数据权限，执行对应的逻辑
     *
     * @param runnable 逻辑
     */
    public static void executeIgnore(Runnable runnable) {
        addDisableDataPermission();
        try {
            runnable.run();
        } finally {
            removeDataPermission();
        }
    }

    /**
     * 忽略数据权限，执行对应的逻辑
     *
     * @param callable 逻辑
     * @return 执行结果
     */
    @SneakyThrows
    public static <T> T executeIgnore(Callable<T> callable) {
        addDisableDataPermission();
        try {
            return callable.call();
        } finally {
            removeDataPermission();
        }
    }

    /** 添加忽略数据权限 */
    public static void addDisableDataPermission() {
        DataPermission dataPermission = getDisableDataPermission();
        DataPermissionContextHolder.add(dataPermission);
    }

    /** 移除数据权限 */
    public static void removeDataPermission() {
        DataPermissionContextHolder.remove();
    }
}
