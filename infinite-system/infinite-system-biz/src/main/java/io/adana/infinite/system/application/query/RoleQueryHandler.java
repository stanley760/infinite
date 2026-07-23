package io.adana.infinite.system.application.query;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.system.domain.repository.RoleRepository;
import io.adana.infinite.system.dto.query.RolePageQuery;
import io.adana.infinite.system.dto.response.RolePageResponse;
import io.adana.infinite.system.dto.response.RoleResponse;
import io.adana.infinite.system.dto.response.RoleSimpleResponse;
import io.adana.infinite.system.infrastructure.converter.RoleConverter;
import io.adana.infinite.system.infrastructure.mapper.RoleMapper;
import io.adana.infinite.system.infrastructure.persistence.po.RoleEntity;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * CQRS 查询端 — 角色所有读操作
 *
 * <p>查询端直接使用 Mapper + PO，绕过领域模型以提升读取性能。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoleQueryHandler {

    private final RoleMapper roleMapper;
    private final RoleRepository roleRepository;
    private final RoleConverter roleConverter;

    /** 分页查询角色 */
    public RolePageResponse findPage(RolePageQuery query) {
        QueryWrapper queryWrapper = QueryWrapper.create();

        if (query.getName() != null && !query.getName().isEmpty()) {
            queryWrapper.and("name LIKE {0}", "%" + query.getName() + "%");
        }
        if (query.getCode() != null && !query.getCode().isEmpty()) {
            queryWrapper.and("code LIKE {0}", "%" + query.getCode() + "%");
        }
        if (query.getStatus() != null) {
            queryWrapper.and("status = {0}", query.getStatus());
        }
        queryWrapper.orderBy("sort", true);

        Page<RoleEntity> page = new Page<>(query.getPageNum(), query.getPageSize());
        Page<RoleEntity> result = roleMapper.paginate(page, queryWrapper);

        List<RoleResponse> responses =
                result.getRecords().stream()
                        .map(roleConverter::toResponse)
                        .collect(Collectors.toList());

        return RolePageResponse.builder()
                .pageNum((int) result.getPageNumber())
                .pageSize((int) result.getPageSize())
                .total(result.getTotalRow())
                .pages((int) result.getTotalPage())
                .records(responses)
                .build();
    }

    /** 根据ID查询角色 */
    public RoleResponse findById(Long roleId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("id = ?", roleId);
        RoleEntity entity = roleMapper.selectOneByQuery(queryWrapper);
        return entity != null ? roleConverter.toResponse(entity) : null;
    }

    /** 根据ID集合查询角色列表 */
    public List<RoleResponse> findByIds(Collection<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return List.of();
        }
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("id IN (?)", roleIds);
        List<RoleEntity> entities = roleMapper.selectListByQuery(queryWrapper);
        return entities.stream().map(roleConverter::toResponse).collect(Collectors.toList());
    }

    /** 获取启用角色的精简列表（用于下拉选择） */
    public List<RoleSimpleResponse> findSimpleList() {
        return roleRepository.findByStatus(CommonStatusEnum.ENABLE.getStatus()).stream()
                .sorted(Comparator.comparing(role -> role.getSort() != null ? role.getSort() : 0))
                .map(this::toSimpleResponse)
                .collect(Collectors.toList());
    }

    private RoleSimpleResponse toSimpleResponse(
            io.adana.infinite.system.domain.model.aggregate.Role role) {
        return RoleSimpleResponse.builder()
                .id(role.getRoleId().getValue())
                .name(role.getName())
                .code(role.getCode())
                .sort(role.getSort())
                .status(role.getStatus())
                .build();
    }
}
