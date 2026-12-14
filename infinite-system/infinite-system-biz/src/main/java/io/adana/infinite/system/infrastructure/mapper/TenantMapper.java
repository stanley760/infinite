package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantEntity;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantPageReqVO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 租户 Mapper
 *
 * <p>租户表是全局表，分页查询须在 {@code TenantUtils.executeIgnore} 中调用。
 *
 * @author stanley
 */
@Mapper
public interface TenantMapper extends BaseMapper<TenantEntity> {

    default Page<TenantEntity> findPage(TenantPageReqVO query) {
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
        queryWrapper.orderBy("id", true);
        return this.paginate(new Page<>(query.getPage(), query.getSize()), queryWrapper);
    }
}
