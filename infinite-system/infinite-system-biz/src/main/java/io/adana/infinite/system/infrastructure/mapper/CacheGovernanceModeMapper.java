package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.infrastructure.persistence.cache.CacheGovernanceModeEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 应用级治理模式 Mapper。
 *
 * @author stanley
 */
@Mapper
public interface CacheGovernanceModeMapper extends BaseMapper<CacheGovernanceModeEntity> {

    default CacheGovernanceModeEntity findByApp(String appName) {
        return this.selectOneByQuery(QueryWrapper.create().where("app_name = {0}", appName));
    }
}
