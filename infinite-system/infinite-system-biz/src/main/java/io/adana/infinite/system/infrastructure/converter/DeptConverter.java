package io.adana.infinite.system.infrastructure.converter;

import io.adana.infinite.system.domain.model.aggregate.Dept;
import io.adana.infinite.system.domain.model.valueobject.DeptId;
import io.adana.infinite.system.dto.response.DeptResponse;
import io.adana.infinite.system.infrastructure.persistence.po.DeptEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * 部门转换器
 *
 * <p>toEntity 使用 MapStruct 自动映射，toDomain 保留手动实现（因为需要静态工厂方法 + clearDomainEvents）
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface DeptConverter {

    @Mapping(source = "deptId.value", target = "id")
    DeptEntity toEntity(Dept dept);

    DeptResponse toResponse(DeptEntity entity);

    /**
     * 部门领域模型 ← 持久化对象
     *
     * <p>手动实现：需要 Dept.create() 静态工厂 + clearDomainEvents()
     */
    default Dept toDomain(DeptEntity entity) {
        if (entity == null) {
            return null;
        }
        Dept dept =
                Dept.create(
                        new DeptId(entity.getId()),
                        entity.getName(),
                        entity.getParentId(),
                        entity.getCreatorId(),
                        entity.getCreatorName());
        dept.setSort(entity.getSort());
        dept.setLeaderUserId(entity.getLeaderUserId());
        dept.setPhone(entity.getPhone());
        dept.setEmail(entity.getEmail());
        dept.setStatus(entity.getStatus());
        dept.clearDomainEvents();
        return dept;
    }
}
