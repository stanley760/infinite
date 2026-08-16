package io.adana.infinite.system.infrastructure.mapper.logger;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.dto.query.OperateLogPageQuery;
import io.adana.infinite.system.infrastructure.persistence.logger.OperateLogEntity;
import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-30 9:18
 */
@Mapper
public interface OperateLogMapper extends BaseMapper<OperateLogEntity> {

    default Page<OperateLogEntity> findPage(OperateLogPageQuery query) {
        QueryWrapper wrapper = QueryWrapper.create();
        if (query.getUserId() != null) {
            wrapper.eq(OperateLogEntity::getUserId, query.getUserId());
        }
        if (query.getBizId() != null) {
            wrapper.eq(OperateLogEntity::getBizId, query.getBizId());
        }
        if (StringUtils.isNotBlank(query.getType())) {
            wrapper.like(OperateLogEntity::getType, query.getType());
        }
        if (StringUtils.isNotBlank(query.getSubType())) {
            wrapper.like(OperateLogEntity::getSubType, query.getSubType());
        }
        if (StringUtils.isNotBlank(query.getAction())) {
            wrapper.like(OperateLogEntity::getAction, query.getAction());
        }
        if (query.getCreateTime() != null && query.getCreateTime().length > 1) {
            wrapper.between(
                    OperateLogEntity::getCreateTime,
                    query.getCreateTime()[0],
                    query.getCreateTime()[1]);
        }

        wrapper.orderBy(OperateLogEntity::getId, false);
        Page<OperateLogEntity> page = new Page<>(query.getPage(), query.getSize());
        return this.paginate(page, wrapper);
    }
}
