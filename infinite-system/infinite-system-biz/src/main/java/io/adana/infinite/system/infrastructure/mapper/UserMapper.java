package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.dto.query.UserPageQuery;
import io.adana.infinite.system.infrastructure.persistence.po.UserEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 Mapper 接口
 *
 * <p>MyBatis-Flex BaseMapper 提供基础 CRUD 操作，自定义查询通过 QueryWrapper 构建。
 */
@Mapper
public interface UserMapper extends BaseMapper<UserEntity> {

    default Page<UserEntity> findPage(UserPageQuery query) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("del_flag = 0");

        if (query.getUsername() != null && !query.getUsername().isEmpty()) {
            queryWrapper.and("username LIKE {0}", "%" + query.getUsername() + "%");
        }
        if (query.getNickName() != null && !query.getNickName().isEmpty()) {
            queryWrapper.and("nickname LIKE {0}", "%" + query.getNickName() + "%");
        }
        if (query.getMobile() != null && !query.getMobile().isEmpty()) {
            queryWrapper.and("mobile = {0}", query.getMobile());
        }
        if (query.getStatus() != null) {
            queryWrapper.and("status = {0}", query.getStatus());
        }
        if (query.getDeptId() != null) {
            queryWrapper.and("dept_id = {0}", query.getDeptId());
        }
        queryWrapper.orderBy("create_time", false);

        Page<UserEntity> page = new Page<>(query.getPageNum(), query.getPageSize());
        return this.paginate(page, queryWrapper);
    }
}
