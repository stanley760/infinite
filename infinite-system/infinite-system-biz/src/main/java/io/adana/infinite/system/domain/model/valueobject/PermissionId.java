package io.adana.infinite.system.domain.model.valueobject;

/**
 * 权限ID值对象
 *
 * <p>封装权限ID，确保类型安全和业务语义
 *
 * @author stanley
 */
public class PermissionId extends LongId {

    public PermissionId(Long value) {
        super(value);
    }
}
