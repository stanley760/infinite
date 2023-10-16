package io.adana.infinite.security.service.impl;

import io.adana.infinite.common.dependencies.domain.consts.CommonConstant;
import io.adana.infinite.security.service.SecurityService;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * @author sakura
 */
@DubboService(version = CommonConstant.DUBBO_SERVICE_VERSION, group = "security")
public class SecurityServiceImpl implements SecurityService {
    @Override
    public String helloDemo() {
        return "hello demo";
    }
}
