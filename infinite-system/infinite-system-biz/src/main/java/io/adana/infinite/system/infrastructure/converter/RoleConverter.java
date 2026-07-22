package io.adana.infinite.system.infrastructure.converter;

import io.adana.infinite.system.domain.model.aggregate.Role;
import io.adana.infinite.system.domain.model.valueobject.RoleId;
import io.adana.infinite.system.dto.enums.DataScopeEnum;
import io.adana.infinite.system.dto.response.RoleResponse;
import io.adana.infinite.system.infrastructure.persistence.po.RoleEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

/**
 * 角色转换器
 *
 * <p>toEntity 使用 MapStruct 自动映射，toDomain 保留手动实现（因为需要静态工厂方法 + clearDomainEvents）
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface RoleConverter {

    @Mapping(source = "roleId.value", target = "id")
    @Mapping(target = "dataScope", qualifiedByName = "dataScopeToCode")
    RoleEntity toEntity(Role role);

    RoleResponse toResponse(RoleEntity entity);

    /**
     * 角色领域模型 ← 持久化对象
     *
     * <p>手动实现：需要 Role.create() 静态工厂 + clearDomainEvents()
     */
    default Role toDomain(RoleEntity entity) {
        if (entity == null) return null;
        Role role =
                Role.create(
                        new RoleId(entity.getId()),
                        entity.getCode(),
                        entity.getName(),
                        entity.getCreatorId(),
                        entity.getCreatorName());
        role.setSort(entity.getSort());
        role.setDataScope(
                entity.getDataScope() != null
                        ? DataScopeEnum.fromCode(entity.getDataScope())
                        : DataScopeEnum.SELF);
        role.setDataScopeDeptIds(entity.getDataScopeDeptIds());
        role.setStatus(entity.getStatus());
        role.setType(entity.getType());
        role.setRemark(entity.getRemark());
        role.clearDomainEvents();
        return role;
    }

    @Named("dataScopeToCode")
    default Integer dataScopeToCode(DataScopeEnum dataScope) {
        return dataScope != null ? dataScope.getCode() : null;
    }
}
