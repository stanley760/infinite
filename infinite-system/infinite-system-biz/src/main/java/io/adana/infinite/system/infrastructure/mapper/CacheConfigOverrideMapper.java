package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.infrastructure.persistence.cache.CacheConfigOverrideEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/**
 * 缓存参数覆盖 Mapper。
 *
 * @author stanley
 */
@Mapper
public interface CacheConfigOverrideMapper extends BaseMapper<CacheConfigOverrideEntity> {

    default List<CacheConfigOverrideEntity> findByApp(String appName) {
        return this.selectListByQuery(
                QueryWrapper.create().where("app_name = {0}", appName).orderBy("group_name", true));
    }

    default CacheConfigOverrideEntity findByUnique(
            String appName, String groupName, String cacheName) {
        return this.selectOneByQuery(
                QueryWrapper.create()
                        .where("app_name = {0}", appName)
                        .and("group_name = {0}", groupName)
                        .and("cache_name = {0}", cacheName));
    }
}
