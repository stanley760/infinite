package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.dto.query.CacheInstancePageQuery;
import io.adana.infinite.system.infrastructure.persistence.cache.CacheInstanceEntity;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/**
 * 缓存实例 Mapper。
 *
 * @author stanley
 */
@Mapper
public interface CacheInstanceMapper extends BaseMapper<CacheInstanceEntity> {

    default Page<CacheInstanceEntity> findPage(CacheInstancePageQuery query) {
        QueryWrapper queryWrapper = QueryWrapper.create();
        if (query.getAppName() != null && !query.getAppName().isEmpty()) {
            queryWrapper.and("app_name = {0}", query.getAppName());
        }
        if (query.getCacheName() != null && !query.getCacheName().isEmpty()) {
            queryWrapper.and("cache_name LIKE {0}", "%" + query.getCacheName() + "%");
        }
        if (query.getCacheType() != null && !query.getCacheType().isEmpty()) {
            queryWrapper.and("cache_type = {0}", query.getCacheType());
        }
        if (query.getStatus() != null) {
            queryWrapper.and("status = {0}", query.getStatus());
        }
        queryWrapper
                .orderBy("app_name", true)
                .orderBy("group_name", true)
                .orderBy("cache_name", true);
        Page<CacheInstanceEntity> page = new Page<>(query.getPage(), query.getSize());
        return this.paginate(page, queryWrapper);
    }

    default CacheInstanceEntity findByUnique(
            String appName, String instanceId, String groupName, String cacheName) {
        QueryWrapper queryWrapper =
                QueryWrapper.create()
                        .where("app_name = {0}", appName)
                        .and("instance_id = {0}", instanceId)
                        .and("group_name = {0}", groupName)
                        .and("cache_name = {0}", cacheName);
        return this.selectOneByQuery(queryWrapper);
    }

    default List<String> findApps() {
        QueryWrapper queryWrapper = QueryWrapper.create().select("app_name").groupBy("app_name");
        return this.selectListByQuery(queryWrapper).stream()
                .map(CacheInstanceEntity::getAppName)
                .toList();
    }

    /** 心跳超时的实例标记离线 */
    default int markOfflineBefore(LocalDateTime threshold) {
        CacheInstanceEntity update = new CacheInstanceEntity();
        update.setStatus(0);
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("status = 1").and("last_heartbeat < {0}", threshold);
        return this.updateByQuery(update, queryWrapper);
    }
}
