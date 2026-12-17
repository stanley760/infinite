package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.infrastructure.persistence.cache.CacheNamespaceEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/**
 * 缓存命名空间审批 Mapper。
 *
 * @author stanley
 */
@Mapper
public interface CacheNamespaceMapper extends BaseMapper<CacheNamespaceEntity> {

    default List<CacheNamespaceEntity> findByApp(String appName) {
        QueryWrapper queryWrapper = QueryWrapper.create();
        if (appName != null && !appName.isEmpty()) {
            queryWrapper.where("app_name = {0}", appName);
        }
        queryWrapper
                .orderBy("app_name", true)
                .orderBy("group_name", true)
                .orderBy("cache_name", true);
        return this.selectListByQuery(queryWrapper);
    }

    default CacheNamespaceEntity findByUnique(String appName, String groupName, String cacheName) {
        return this.selectOneByQuery(
                QueryWrapper.create()
                        .where("app_name = {0}", appName)
                        .and("group_name = {0}", groupName)
                        .and("cache_name = {0}", cacheName));
    }
}
