package io.adana.infinite.security.service.impl;

import io.adana.infinite.security.service.SecurityService;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * @author sakura
 */
@DubboService(version = "1.0.0", group = "security")
public class SecurityServiceImpl implements SecurityService {
    @Override
    public String helloDemo() {
        return "hello demo";
    }
}
