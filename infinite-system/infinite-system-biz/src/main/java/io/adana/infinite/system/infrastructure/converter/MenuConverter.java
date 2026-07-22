package io.adana.infinite.system.infrastructure.converter;

import io.adana.infinite.system.domain.model.aggregate.Menu;
import io.adana.infinite.system.domain.model.valueobject.MenuId;
import io.adana.infinite.system.dto.enums.MenuTypeEnum;
import io.adana.infinite.system.dto.response.MenuResponse;
import io.adana.infinite.system.infrastructure.persistence.po.MenuEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

/**
 * 菜单转换器
 *
 * <p>toEntity 使用 MapStruct 自动映射（含 Boolean↔Integer 和枚举转换）， toDomain 保留手动实现（因为需要静态工厂方法 +
 * clearDomainEvents）
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface MenuConverter {

    @Mapping(source = "menuId.value", target = "id")
    @Mapping(target = "type", qualifiedByName = "menuTypeToCode")
    @Mapping(target = "visible", qualifiedByName = "booleanToInt")
    @Mapping(target = "keepAlive", qualifiedByName = "booleanToInt")
    @Mapping(target = "alwaysShow", qualifiedByName = "booleanToInt")
    MenuEntity toEntity(Menu menu);

    @Mapping(target = "visible", qualifiedByName = "intToBoolean")
    @Mapping(target = "keepAlive", qualifiedByName = "intToBoolean")
    @Mapping(target = "alwaysShow", qualifiedByName = "intToBoolean")
    MenuResponse toResponse(MenuEntity entity);

    /**
     * 菜单领域模型 ← 持久化对象
     *
     * <p>手动实现：需要 Menu.create() 静态工厂 + clearDomainEvents()
     */
    default Menu toDomain(MenuEntity entity) {
        if (entity == null) return null;
        Menu menu =
                Menu.create(
                        new MenuId(entity.getId()),
                        entity.getName(),
                        entity.getParentId(),
                        entity.getType() != null ? MenuTypeEnum.fromCode(entity.getType()) : null,
                        entity.getCreatorId(),
                        entity.getCreatorName());
        menu.setPermission(entity.getPermission());
        menu.setSort(entity.getSort());
        menu.setPath(entity.getPath());
        menu.setIcon(entity.getIcon());
        menu.setComponent(entity.getComponent());
        menu.setComponentName(entity.getComponentName());
        menu.setStatus(entity.getStatus());
        menu.setVisible(entity.getVisible() != null && entity.getVisible() == 1);
        menu.setKeepAlive(entity.getKeepAlive() != null && entity.getKeepAlive() == 1);
        menu.setAlwaysShow(entity.getAlwaysShow() != null && entity.getAlwaysShow() == 1);
        menu.clearDomainEvents();
        return menu;
    }

    @Named("menuTypeToCode")
    default Integer menuTypeToCode(MenuTypeEnum type) {
        return type != null ? type.getCode() : null;
    }

    @Named("booleanToInt")
    default Integer booleanToInt(Boolean value) {
        return value != null && value ? 1 : 0;
    }

    @Named("intToBoolean")
    default Boolean intToBoolean(Integer value) {
        return value != null && value == 1;
    }
}
