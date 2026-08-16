package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.dto.query.DeptListQuery;
import io.adana.infinite.system.infrastructure.persistence.dept.DeptEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/**
 * 部门 Mapper 接口
 *
 * @author stanley
 */
@Mapper
public interface DeptMapper extends BaseMapper<DeptEntity> {

    default List<DeptEntity> findList(DeptListQuery query) {
        QueryWrapper queryWrapper = QueryWrapper.create();

        if (query.getName() != null && !query.getName().isEmpty()) {
            queryWrapper.and("name LIKE {0}", "%" + query.getName() + "%");
        }
        if (query.getStatus() != null) {
            queryWrapper.and("status = {0}", query.getStatus());
        }
        queryWrapper.orderBy("sort", true);

        return this.selectListByQuery(queryWrapper);
    }
}
