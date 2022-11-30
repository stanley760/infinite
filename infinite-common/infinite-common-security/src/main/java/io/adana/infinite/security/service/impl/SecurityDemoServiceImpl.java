package io.adana.infinite.security.service.impl;

import io.adana.infinite.security.service.SecurityDemoService;
import org.apache.dubbo.config.annotation.Service;

/**
 * @author sakura
 */
@Service(version = "1.0.0", group = "security")
public class SecurityDemoServiceImpl implements SecurityDemoService {
    @Override
    public String helloDemo() {
        return "hello demo";
    }
}
