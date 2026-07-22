package io.adana.infinite.system.application.query;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.domain.repository.DeptRepository;
import io.adana.infinite.system.dto.query.DeptListQuery;
import io.adana.infinite.system.dto.response.DeptResponse;
import io.adana.infinite.system.dto.response.DeptSimpleResponse;
import io.adana.infinite.system.infrastructure.converter.DeptConverter;
import io.adana.infinite.system.infrastructure.mapper.DeptMapper;
import io.adana.infinite.system.infrastructure.persistence.po.DeptEntity;
import java.util.List;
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
        return deptRepository.findByStatus(1).stream()
                .map(this::toSimpleResponse)
                .collect(Collectors.toList());
    }

    /** 根据ID查询部门 */
    public DeptResponse findById(Long deptId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("id = ?", deptId).and("del_flag = 0");
        DeptEntity entity = deptMapper.selectOneByQuery(queryWrapper);
        return entity != null ? deptConverter.toResponse(entity) : null;
    }

    /** 获取指定部门的所有子部门（递归） */
    public List<DeptResponse> findChildDepts(Long deptId) {
        return deptRepository.findChildDepts(deptId).stream()
                .map(this::toSimpleResponseFromDomain)
                .collect(Collectors.toList());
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
