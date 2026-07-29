package io.adana.infinite.security.config.security;

import io.adana.infinite.framework.common.system.oauth2.OAuth2TokenCommonApi;
import io.adana.infinite.framework.common.system.permission.PermissionCommonApi;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
public class InfiniteSecurityRpcAutoConfiguration {

    @DubboReference
    private OAuth2TokenCommonApi oauth2TokenApi;

    @DubboReference
    private PermissionCommonApi permissionApi;

    @Bean
    public OAuth2TokenCommonApi oauth2TokenCommonApi() {
        return oauth2TokenApi;
    }

    @Bean
    public PermissionCommonApi permissionCommonApi() {
        return permissionApi;
    }
}
