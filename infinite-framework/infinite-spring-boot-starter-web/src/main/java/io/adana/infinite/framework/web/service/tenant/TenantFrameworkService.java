package io.adana.infinite.framework.web.service.tenant;

import java.util.List;

/**
 * 多租户框架 Service 接口
 *
 * @author stanley
 */
public interface TenantFrameworkService {

    /**
     * 获得所有租户编号
     *
     * @return 租户编号列表
     */
    List<Long> getTenantIds();

    /**
     * 校验租户是否合法
     *
     * @param id 租户编号
     */
    void validTenant(Long id);
}
