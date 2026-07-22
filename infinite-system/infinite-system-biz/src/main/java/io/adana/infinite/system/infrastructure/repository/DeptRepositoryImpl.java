package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.domain.model.aggregate.Dept;
import io.adana.infinite.system.domain.model.valueobject.DeptId;
import io.adana.infinite.system.domain.repository.DeptRepository;
import io.adana.infinite.system.infrastructure.converter.DeptConverter;
import io.adana.infinite.system.infrastructure.mapper.DeptMapper;
import io.adana.infinite.system.infrastructure.persistence.po.DeptEntity;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * 部门仓储实现
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class DeptRepositoryImpl implements DeptRepository {

    private final DeptMapper deptMapper;
    private final DeptConverter deptConverter;

    @Override
    public Dept save(Dept dept) {
        DeptEntity entity = deptConverter.toEntity(dept);

        if (entity.getId() == null) {
            deptMapper.insert(entity);
        } else {
            deptMapper.update(entity);
        }

        return dept;
    }

    @Override
    public Optional<Dept> findById(DeptId deptId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("id = ?", deptId.getValue()).and("del_flag = 0");
        DeptEntity entity = deptMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::toDept);
    }

    @Override
    public List<Dept> findByIds(List<Long> deptIds) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("id IN (?)", deptIds).and("del_flag = 0");
        List<DeptEntity> entities = deptMapper.selectListByQuery(queryWrapper);
        return entities.stream().map(this::toDept).collect(Collectors.toList());
    }

    @Override
    public List<Dept> findByStatus(Integer status) {
        QueryWrapper queryWrapper =
                QueryWrapper.create()
                        .where("status = ?", status)
                        .and("del_flag = 0")
                        .orderBy("sort", true);
        List<DeptEntity> entities = deptMapper.selectListByQuery(queryWrapper);
        return entities.stream().map(this::toDept).collect(Collectors.toList());
    }

    @Override
    public List<Dept> findByParentId(Long parentId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("parent_id = ?", parentId).and("del_flag = 0");
        List<DeptEntity> entities = deptMapper.selectListByQuery(queryWrapper);
        return entities.stream().map(this::toDept).collect(Collectors.toList());
    }

    @Override
    public List<Dept> findChildDepts(Long parentId) {
        // 递归查询所有子部门
        List<Dept> result = new java.util.ArrayList<>();
        collectChildDepts(parentId, result);
        return result;
    }

    private void collectChildDepts(Long parentId, List<Dept> result) {
        List<Dept> children = findByParentId(parentId);
        for (Dept child : children) {
            result.add(child);
            collectChildDepts(child.getDeptId().getValue(), result);
        }
    }

    @Override
    public List<Dept> findAll() {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("del_flag = 0").orderBy("sort", true);
        List<DeptEntity> entities = deptMapper.selectListByQuery(queryWrapper);
        return entities.stream().map(this::toDept).collect(Collectors.toList());
    }

    @Override
    public void delete(Dept dept) {
        dept.delete(0L, "system");
        DeptEntity entity = deptConverter.toEntity(dept);
        deptMapper.update(entity);
    }

    @Override
    public long count() {
        QueryWrapper queryWrapper = QueryWrapper.create().where("del_flag = 0");
        return deptMapper.selectCountByQuery(queryWrapper);
    }

    private Dept toDept(DeptEntity entity) {
        Dept dept = deptConverter.toDomain(entity);
        if (dept != null) {
            dept.clearDomainEvents();
        }
        return dept;
    }
}
