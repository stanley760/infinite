package io.adana.infinite.system.infrastructure.repository;

import io.adana.infinite.system.domain.model.entity.UserDepartment;
import io.adana.infinite.system.domain.po.UserDeptEntity;
import io.adana.infinite.system.domain.repository.UserDepartmentRepository;
import io.adana.infinite.system.infrastructure.mapper.UserDepartmentMapper;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/** 用户部门仓储实现 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class UserDepartmentRepositoryImpl implements UserDepartmentRepository {

    private final UserDepartmentMapper userDepartmentMapper;

    @Override
    public void save(UserDepartment userDepartment) {
        log.info(
                "Saving user department association: userId={}, deptId={}",
                userDepartment.getUserId(),
                userDepartment.getDeptId());

        UserDeptEntity entity = new UserDeptEntity();
        entity.setUserId(userDepartment.getUserId());
        entity.setDeptId(userDepartment.getDeptId());
        entity.setCreateTime(userDepartment.getAssignedTime());

        userDepartmentMapper.insertOrUpdate(entity);
    }

    @Override
    public Optional<UserDepartment> findByUserId(Long userId) {
        log.info("Finding user department association by user ID: {}", userId);

        UserDeptEntity entity = userDepartmentMapper.selectByUserId(userId);

        if (entity == null) {
            return Optional.empty();
        }

        UserDepartment userDepartment =
                new UserDepartment(entity.getUserId(), entity.getDeptId(), true);

        return Optional.of(userDepartment);
    }

    @Override
    public List<Long> findUserIdsByDeptId(Long deptId) {
        log.info("Finding user IDs by department ID: {}", deptId);

        return userDepartmentMapper.selectUserIdsByDeptId(deptId);
    }

    @Override
    public void deleteByUserId(Long userId) {
        log.info("Deleting user department association by user ID: {}", userId);

        userDepartmentMapper.deleteByUserId(userId);
    }

    @Override
    public void deleteByDeptId(Long deptId) {
        log.info("Deleting user department associations by department ID: {}", deptId);

        userDepartmentMapper.deleteByDeptId(deptId);
    }
}
