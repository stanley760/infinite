package io.adana.infinite.system.domain.model.valueobject;

/**
 * 菜单ID值对象
 *
 * <p>封装菜单ID，确保类型安全和业务语义
 *
 * @author stanley
 */
public class MenuId extends LongId {

    public MenuId(Long value) {
        super(value);
    }
}
