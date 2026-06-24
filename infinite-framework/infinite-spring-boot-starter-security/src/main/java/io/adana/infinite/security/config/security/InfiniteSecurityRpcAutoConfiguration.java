package io.adana.infinite.security.config.security;

import io.adana.infinite.framework.common.system.oauth2.OAuth2TokenCommonApi;
import io.adana.infinite.framework.common.system.permission.PermissionCommonApi;
import io.adana.infinite.security.interceptor.LoginUserRequestInterceptor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

/**
 * Security 使用到 Feign 的配置项
 *
 * @author ss
 */
@AutoConfiguration
@EnableFeignClients(
        clients = {
            OAuth2TokenCommonApi.class, // 主要是引入相关的 API 服务
            PermissionCommonApi.class
        })
public class InfiniteSecurityRpcAutoConfiguration {

    @Bean
    public LoginUserRequestInterceptor loginUserRequestInterceptor() {
        return new LoginUserRequestInterceptor();
    }
}
