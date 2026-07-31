package io.adana.infinite.system.domain.model.valueobject;

import io.adana.infinite.framework.web.domain.valueobject.LongId;

/**
 * 部门ID值对象
 *
 * <p>封装部门ID，确保类型安全和业务语义
 *
 * @author stanley
 */
public class DeptId extends LongId {

    public DeptId(Long value) {
        super(value);
    }
}
