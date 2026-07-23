package io.adana.infinite.framework.data.permission.context;

import com.alibaba.ttl.TransmittableThreadLocal;
import io.adana.infinite.framework.data.permission.annotation.DataPermission;
import java.util.LinkedList;
import java.util.List;

/**
 * {@link DataPermission} 注解的 Context 上下文
 *
 * <p>使用 LinkedList 的原因：可能存在方法的嵌套调用，需要栈式管理。
 *
 * @author stanley
 */
public class DataPermissionContextHolder {

    /** 使用 TTL 支持跨线程传递 */
    private static final ThreadLocal<LinkedList<DataPermission>> DATA_PERMISSIONS =
            TransmittableThreadLocal.withInitial(LinkedList::new);

    /** 禁用标记，用于 RPC 传播场景 */
    private static final ThreadLocal<Boolean> DISABLE_FLAGS = TransmittableThreadLocal.withInitial(() -> false);

    /**
     * 获得当前的 DataPermission 注解
     *
     * @return DataPermission 注解，可能为 null
     */
    public static DataPermission get() {
        return DATA_PERMISSIONS.get().peekLast();
    }

    /**
     * 入栈 DataPermission 注解
     *
     * @param dataPermission DataPermission 注解
     */
    public static void add(DataPermission dataPermission) {
        DATA_PERMISSIONS.get().addLast(dataPermission);
    }

    /**
     * 出栈 DataPermission 注解
     *
     * @return DataPermission 注解
     */
    public static DataPermission remove() {
        DataPermission dataPermission = DATA_PERMISSIONS.get().removeLast();
        // 无元素时，清空 ThreadLocal
        if (DATA_PERMISSIONS.get().isEmpty()) {
            DATA_PERMISSIONS.remove();
        }
        return dataPermission;
    }

    /**
     * 获得所有 DataPermission
     *
     * @return DataPermission 队列
     */
    public static List<DataPermission> getAll() {
        return DATA_PERMISSIONS.get();
    }

    /**
     * 清空上下文
     */
    public static void clear() {
        DATA_PERMISSIONS.remove();
        DISABLE_FLAGS.remove();
    }

    // ========== 禁用标记 ==========

    /**
     * 判断数据权限是否被禁用
     *
     * <p>当通过 {@code @DataPermission(enable=false)} 或 RPC 传播标记禁用时返回 true。
     *
     * @return 是否禁用
     */
    public static boolean isDisabled() {
        // 优先检查 RPC 禁用标记
        if (DISABLE_FLAGS.get()) {
            return true;
        }
        // 检查注解栈中是否有禁用
        DataPermission dataPermission = get();
        return dataPermission != null && !dataPermission.enable();
    }

    /**
     * 设置禁用标记（用于 RPC 传播）
     *
     * @param disabled 是否禁用
     */
    public static void setDisabled(boolean disabled) {
        DISABLE_FLAGS.set(disabled);
    }
}
