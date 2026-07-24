package io.adana.infinite.system.application.query;

import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.utils.DateUtil;
import io.adana.infinite.framework.common.utils.collection.CollectionUtil;
import io.adana.infinite.system.common.exception.TenantException;
import io.adana.infinite.system.infrastructure.mapper.TenantMapper;
import io.adana.infinite.system.infrastructure.persistence.po.TenantEntity;
import jakarta.annotation.Resource;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * CQRS 查询端 — 租户查询
 *
 * @author stanley
 * @version 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TenantQueryHandler {

    @Resource private TenantMapper tenantMapper;

    /**
     * 获得所有租户
     *
     * @return 租户编号数组
     */
    public List<Long> getTenantIdList() {
        List<TenantEntity> tenants = tenantMapper.selectAll();
        return CollectionUtil.convertList(tenants, TenantEntity::getId);
    }

    /**
     * 校验租户是否合法
     *
     * @param id 租户编号
     */
    public void validTenant(Long id) {
        TenantEntity tenant = getTenant(id);

        Asserts.isFalse(tenant == null).throwException(TenantException.TENANT_NOT_EXISTS);

        Asserts.isFalse(
                        tenant.getStatus().equals(CommonStatusEnum.DISABLE.getStatus()),
                        tenant.getName())
                .throwException(TenantException.TENANT_DISABLE);

        Asserts.isFalse(DateUtil.isExpired(tenant.getExpireTime()), tenant.getName())
                .throwException(TenantException.TENANT_EXPIRE);
    }

    public TenantEntity getTenant(Long id) {
        return tenantMapper.selectOneById(id);
    }
}
