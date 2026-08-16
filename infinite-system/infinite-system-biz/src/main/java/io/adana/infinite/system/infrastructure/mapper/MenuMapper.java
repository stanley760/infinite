package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.dto.query.MenuListQuery;
import io.adana.infinite.system.infrastructure.persistence.menu.MenuEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/**
 * 菜单 Mapper 接口
 *
 * @author stanley
 */
@Mapper
public interface MenuMapper extends BaseMapper<MenuEntity> {

    default List<MenuEntity> findList(MenuListQuery query) {
        QueryWrapper queryWrapper = QueryWrapper.create();

        if (query.getName() != null && !query.getName().isEmpty()) {
            queryWrapper.and("name LIKE {0}", "%" + query.getName() + "%");
        }
        if (query.getStatus() != null) {
            queryWrapper.and("status = {0}", query.getStatus());
        }
        if (query.getType() != null) {
            queryWrapper.and("type = {0}", query.getType());
        }
        queryWrapper.orderBy("sort", true);

        return this.selectListByQuery(queryWrapper);
    }
}
