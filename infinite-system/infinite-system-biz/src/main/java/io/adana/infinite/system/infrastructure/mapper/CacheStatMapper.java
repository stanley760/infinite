package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.dto.query.CacheStatHistoryQuery;
import io.adana.infinite.system.infrastructure.persistence.cache.CacheStatEntity;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/**
 * 缓存统计 Mapper。
 *
 * @author stanley
 */
@Mapper
public interface CacheStatMapper extends BaseMapper<CacheStatEntity> {

    /** 历史曲线查询，限量 2000 行防止大范围查询拖垮页面 */
    default List<CacheStatEntity> findHistory(CacheStatHistoryQuery query) {
        QueryWrapper queryWrapper =
                QueryWrapper.create()
                        .where("app_name = {0}", query.getAppName())
                        .and("cache_name = {0}", query.getCacheName())
                        .and("stat_end >= {0}", query.getStartTime())
                        .and("stat_end <= {0}", query.getEndTime());
        if (query.getInstanceId() != null && !query.getInstanceId().isEmpty()) {
            queryWrapper.and("instance_id = {0}", query.getInstanceId());
        }
        if (query.getGroupName() != null && !query.getGroupName().isEmpty()) {
            queryWrapper.and("group_name = {0}", query.getGroupName());
        }
        queryWrapper.orderBy("stat_end", true).limit(2000);
        return this.selectListByQuery(queryWrapper);
    }

    default int deleteBefore(LocalDateTime threshold) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("stat_end < {0}", threshold);
        return this.deleteByQuery(queryWrapper);
    }
}
