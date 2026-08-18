package io.adana.infinite.system.application.command.dept.query;

import io.adana.infinite.framework.cache.annotation.Cached;
import io.adana.infinite.framework.cache.core.domain.enums.CacheType;
import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.utils.collection.CollectionUtil;
import io.adana.infinite.framework.data.permission.annotation.DataPermission;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.repository.DeptRepository;
import io.adana.infinite.system.dto.query.DeptListQuery;
import io.adana.infinite.system.dto.response.DeptResponse;
import io.adana.infinite.system.dto.response.DeptSimpleResponse;
import io.adana.infinite.system.infrastructure.converter.DeptConverter;
import io.adana.infinite.system.infrastructure.mapper.DeptMapper;
import io.adana.infinite.system.infrastructure.persistence.dept.DeptEntity;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * CQRS 查询端 — 部门所有读操作
 *
 * <p>查询端直接使用 Mapper + PO，绕过领域模型以提升读取性能。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeptQueryHandler {

    private final DeptMapper deptMapper;
    private final DeptRepository deptRepository;
    private final DeptConverter deptConverter;

    /** 获取部门列表 */
    public List<DeptResponse> findList(DeptListQuery query) {
        List<DeptEntity> entities = deptMapper.findList(query);
        return entities.stream().map(deptConverter::toResponse).collect(Collectors.toList());
    }

    /** 获取启用部门的精简列表（用于下拉选择） */
    public List<DeptSimpleResponse> findSimpleList() {
        return deptRepository.findByStatus(CommonStatusEnum.ENABLE.getStatus()).stream()
                .map(this::toSimpleResponse)
                .collect(Collectors.toList());
    }

    /** 根据ID查询部门 */
    public DeptResponse findById(Long deptId) {
        DeptEntity entity = deptMapper.selectOneById(deptId);
        return entity != null ? deptConverter.toResponse(entity) : null;
    }

    /** 获取指定部门的所有子部门（递归） */
    public List<DeptResponse> findChildDepts(Long deptId) {
        return deptRepository.findChildDepts(deptId).stream()
                .map(this::toSimpleResponseFromDomain)
                .collect(Collectors.toList());
    }

    // todo permisssion 模块调用
    @DataPermission(enable = false)
    @Cached(
            name = "sysDept:",
            key = "#deptId",
            expire = 3600,
            cacheType = CacheType.MIXED,
            syncLocal = true)
    public Set<Long> getChildDeptIdListFromCache(Long deptId) {
        List<DeptResponse> depts = findChildDepts(deptId);
        return CollectionUtil.convertSet(depts, DeptResponse::getId);
    }

    /**
     * 校验部门列表中的部门均存在且处于启用状态。
     *
     * <p>用户创建/更新时调用，防止分配不存在或已禁用的部门。
     *
     * @param deptIds 部门ID集合（null 或空则跳过）
     */
    public void validateDeptList(Collection<Long> deptIds) {
        if (deptIds == null || deptIds.isEmpty()) {
            return;
        }
        for (Long deptId : deptIds) {
            if (deptId == null) {
                continue;
            }
            DeptEntity entity = deptMapper.selectOneById(deptId);
            if (entity == null || !CommonStatusEnum.ENABLE.getStatus().equals(entity.getStatus())) {
                throw new ServerException(
                        UserDomainException.DEPT_NOT_FOUND_OR_DISABLED.getMsg(),
                        UserDomainException.DEPT_NOT_FOUND_OR_DISABLED.getCode());
            }
        }
    }

    private DeptSimpleResponse toSimpleResponse(
            io.adana.infinite.system.domain.model.aggregate.Dept dept) {
        return DeptSimpleResponse.builder()
                .id(dept.getDeptId().getValue())
                .name(dept.getName())
                .parentId(dept.getParentId())
                .sort(dept.getSort())
                .build();
    }

    private DeptResponse toSimpleResponseFromDomain(
            io.adana.infinite.system.domain.model.aggregate.Dept dept) {
        return DeptResponse.builder()
                .id(dept.getDeptId().getValue())
                .name(dept.getName())
                .parentId(dept.getParentId())
                .sort(dept.getSort())
                .leaderUserId(dept.getLeaderUserId())
                .phone(dept.getPhone())
                .email(dept.getEmail())
                .status(dept.getStatus())
                .build();
    }
}
