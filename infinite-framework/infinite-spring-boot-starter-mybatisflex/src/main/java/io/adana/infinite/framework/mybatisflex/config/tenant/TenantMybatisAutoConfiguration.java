package io.adana.infinite.framework.mybatisflex.config.tenant;

import com.mybatisflex.core.tenant.TenantManager;
import com.mybatisflex.spring.boot.MyBatisFlexCustomizer;
import io.adana.infinite.framework.common.domain.po.TenantProperties;
import io.adana.infinite.framework.mybatisflex.factory.InfiniteTenantFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * 多租户 MyBatis-Flex 自动配置
 *
 * <p>注册 {@link InfiniteTenantFactory} 到 {@link TenantManager}， 配置全局租户列名，实现 SQL 自动追加 {@code WHERE
 * tenant_id = ?}。
 *
 * @author stanley
 */
@AutoConfiguration
@EnableConfigurationProperties(TenantProperties.class)
@ConditionalOnClass(name = "com.mybatisflex.core.FlexGlobalConfig")
@ConditionalOnProperty(prefix = "infinite.tenant", value = "enable", matchIfMissing = true)
public class TenantMybatisAutoConfiguration {

    @Bean
    public InfiniteTenantFactory infiniteTenantFactory(TenantProperties properties) {
        return new InfiniteTenantFactory(properties.getIgnoreTables());
    }

    @Bean
    public MyBatisFlexCustomizer tenantMybatisFlexCustomizer(InfiniteTenantFactory tenantFactory) {
        return globalConfig -> {
            // 注册 TenantFactory 到 TenantManager
            TenantManager.setTenantFactory(tenantFactory);
            // 设置全局租户列名（作为默认值，具体表通过 @Column(tenantId = true) 指定）
            globalConfig.setTenantColumn("tenant_id");
        };
    }
}
