package io.adana.infinite.security.config.security;

import com.mzt.logapi.service.ILogRecordService;
import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.system.permission.PermissionCommonApi;
import io.adana.infinite.framework.common.utils.jwt.JwtTokenVerifier;
import io.adana.infinite.framework.common.utils.jwt.RemoteJwksPublicKeyProvider;
import io.adana.infinite.framework.web.exception.GlobalExceptionHandler;
import io.adana.infinite.security.context.TransmittableThreadLocalSecurityContextHolderStrategy;
import io.adana.infinite.security.filter.TokenAuthenticationFilter;
import io.adana.infinite.security.handler.AccessDeniedHandlerImpl;
import io.adana.infinite.security.handler.AuthenticationEntryPointImpl;
import io.adana.infinite.security.service.operatelog.OperateLogRecordServiceImpl;
import io.adana.infinite.security.service.security.SecurityFrameworkService;
import io.adana.infinite.security.service.security.SecurityFrameworkServiceImpl;
import jakarta.annotation.Resource;
import java.time.Duration;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.MethodInvokingFactoryBean;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureOrder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

/**
 * Spring Security 自动配置类，主要用于相关组件的配置 参见 <a
 * href="https://stackoverflow.com/questions/53847050/spring-boot-delegatebuilder-cannot-be-null-on-autowiring-authenticationmanager">...</a>
 * 文档。
 *
 * @author ss
 */
@AutoConfiguration
@AutoConfigureOrder(-1) // 目的：先于 Spring Security 自动配置，避免一键改包后，org.* 基础包无法生效
@EnableConfigurationProperties(SecurityProperties.class)
public class InfiniteSecurityAutoConfiguration {

    @Resource private SecurityProperties securityProperties;

    @DubboReference(
            version = RpcConstant.SYSTEM_VERSION,
            group = RpcConstant.SYSTEM_GROUP,
            timeout = 5000,
            retries = 2,
            check = false)
    private PermissionCommonApi permissionApi;

    /** 认证失败处理类 Bean */
    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return new AuthenticationEntryPointImpl();
    }

    /** 权限不够处理器 Bean */
    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return new AccessDeniedHandlerImpl();
    }

    /**
     * Spring Security 加密器 考虑到安全性，这里采用 BCryptPasswordEncoder 加密器
     *
     * @see <a href="http://stackabuse.com/password-encoding-with-spring-security/">Password
     *     Encoding with Spring Security</a>
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(securityProperties.getPasswordEncoderLength());
    }

    /**
     * JWKS 公钥获取器（校验方）
     *
     * <p>仅在配置 infinite.security.jwt.jwks-uri 时启用；启动拉取 + 定时刷新 + 未知 kid 强制刷新， 刷新失败保留旧公钥
     */
    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(prefix = "infinite.security.jwt", name = "jwks-uri")
    public RemoteJwksPublicKeyProvider jwksPublicKeyProvider() {
        SecurityProperties.Jwt jwt = securityProperties.getJwt();
        Duration refreshInterval =
                jwt.getCacheRefresh() == null ? Duration.ofMinutes(10) : jwt.getCacheRefresh();
        return new RemoteJwksPublicKeyProvider(jwt.getJwksUri(), refreshInterval);
    }

    /** JWT 本地验签器（RS256 固定算法，必验 iss/exp/tid） */
    @Bean
    @ConditionalOnBean(RemoteJwksPublicKeyProvider.class)
    public JwtTokenVerifier jwtTokenVerifier(RemoteJwksPublicKeyProvider publicKeyProvider) {
        return new JwtTokenVerifier(securityProperties.getJwt().getIssuer(), publicKeyProvider);
    }

    /**
     * Token 认证过滤器 Bean
     *
     * <p>token 校验走本地验签（{@link JwtTokenVerifier}），不再经 Dubbo 远程调用；未配置 jwks-uri 时 verifier 为空，仅信任网关注入的
     * login-user header。
     */
    @Bean
    public TokenAuthenticationFilter authenticationTokenFilter(
            GlobalExceptionHandler globalExceptionHandler,
            ObjectProvider<JwtTokenVerifier> jwtTokenVerifier) {
        return new TokenAuthenticationFilter(
                securityProperties, globalExceptionHandler, jwtTokenVerifier.getIfAvailable());
    }

    @Bean("ss") // 使用 Spring Security 的缩写，方便使用
    public SecurityFrameworkService securityFrameworkService() {
        return new SecurityFrameworkServiceImpl(permissionApi);
    }

    /**
     * 声明调用 {@link SecurityContextHolder#setStrategyName(String)} 方法， 设置使用 {@link
     * TransmittableThreadLocalSecurityContextHolderStrategy} 作为 Security 的上下文策略
     */
    @Bean
    public MethodInvokingFactoryBean securityContextHolderMethodInvokingFactoryBean() {
        MethodInvokingFactoryBean methodInvokingFactoryBean = new MethodInvokingFactoryBean();
        methodInvokingFactoryBean.setTargetClass(SecurityContextHolder.class);
        methodInvokingFactoryBean.setTargetMethod("setStrategyName");
        methodInvokingFactoryBean.setArguments(
                TransmittableThreadLocalSecurityContextHolderStrategy.class.getName());
        return methodInvokingFactoryBean;
    }

    @Bean
    @Primary
    public ILogRecordService iLogRecordService() {
        return new OperateLogRecordServiceImpl();
    }
}
