package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.dto.query.PostPageQuery;
import io.adana.infinite.system.infrastructure.persistence.post.PostEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 岗位 Mapper 接口
 *
 * @author ss
 */
@Mapper
public interface PostMapper extends BaseMapper<PostEntity> {

    public default Page<PostEntity> findPage(PostPageQuery query) {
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

        Page<PostEntity> page = new Page<>(query.getPage(), query.getSize());
        return this.paginate(page, queryWrapper);
    }
}
