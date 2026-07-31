package io.adana.infinite.system.domain.model.valueobject;

import io.adana.infinite.framework.web.domain.valueobject.LongId;

/**
 * 角色ID值对象
 *
 * <p>封装角色ID，确保类型安全和业务语义
 *
 * @author stanley
 */
public class RoleId extends LongId {

    public RoleId(Long value) {
        super(value);
    }
}
