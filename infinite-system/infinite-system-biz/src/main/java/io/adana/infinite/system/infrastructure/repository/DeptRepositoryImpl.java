package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.util.CollectionUtil;
import io.adana.infinite.framework.common.utils.collection.CollectionOptional;
import io.adana.infinite.system.domain.model.aggregate.Dept;
import io.adana.infinite.system.domain.model.valueobject.DeptId;
import io.adana.infinite.system.domain.repository.DeptRepository;
import io.adana.infinite.system.infrastructure.converter.DeptConverter;
import io.adana.infinite.system.infrastructure.mapper.DeptMapper;
import io.adana.infinite.system.infrastructure.persistence.dept.DeptEntity;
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
    public boolean save(Dept dept) {
        DeptEntity entity = deptConverter.toEntity(dept);
        boolean result;
        if (entity.getId() == null) {
            // 新建：MyBatis-Flex 通过 @Id(keyType = Generator, value = "definedId") 自动生成 ID
            int save = deptMapper.insert(entity);
            result = save > 0;
            // 回填自动生成的 ID 到聚合根
            dept.assignId(new DeptId(entity.getId()));
        } else {
            int update = deptMapper.update(entity);
            result = update > 0;
        }

        return result;
    }

    @Override
    public Optional<Dept> findById(DeptId deptId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id = ?", deptId.getValue());
        DeptEntity entity = deptMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::toDept);
    }

    @Override
    public List<Dept> findByIds(List<Long> deptIds) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id IN (?)", deptIds);
        List<DeptEntity> entities = deptMapper.selectListByQuery(queryWrapper);

        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toDept)
                .collect(Collectors.toList());
    }

    @Override
    public List<Dept> findByStatus(Integer status) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("status = ?", status).orderBy("sort", true);
        List<DeptEntity> entities = deptMapper.selectListByQuery(queryWrapper);

        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toDept)
                .collect(Collectors.toList());
    }

    @Override
    public List<Dept> findByParentId(Long parentId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("parent_id = ?", parentId);
        List<DeptEntity> entities = deptMapper.selectListByQuery(queryWrapper);

        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toDept)
                .collect(Collectors.toList());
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
        QueryWrapper queryWrapper = QueryWrapper.create().orderBy("sort", true);
        List<DeptEntity> entities = deptMapper.selectListByQuery(queryWrapper);

        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toDept)
                .collect(Collectors.toList());
    }

    @Override
    public Dept findByParentIdAndName(Long parentId, String name) {
        QueryWrapper queryWrapper =
                QueryWrapper.create()
                        .eq(DeptEntity::getParentId, parentId)
                        .eq(DeptEntity::getName, name);
        DeptEntity deptEntity = deptMapper.selectOneByQuery(queryWrapper);
        return deptConverter.toDomain(deptEntity);
    }

    @Override
    public Boolean delete(Dept dept) {
        DeptEntity entity = deptConverter.toEntity(dept);
        int delete = deptMapper.delete(entity);
        return delete > 0;
    }

    public Boolean deleteByIds(List<Long> deptIds) {
        if (CollectionUtil.isEmpty(deptIds)) {
            return false;
        }
        int cnt = deptMapper.deleteBatchByIds(deptIds);
        return cnt > 0;
    }

    @Override
    public long count() {
        QueryWrapper queryWrapper = QueryWrapper.create();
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
