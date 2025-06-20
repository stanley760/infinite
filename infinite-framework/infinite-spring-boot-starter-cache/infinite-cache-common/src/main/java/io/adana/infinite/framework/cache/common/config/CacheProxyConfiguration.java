package io.adana.infinite.framework.cache.common.config;

import io.adana.infinite.framework.cache.common.config.annotation.EnableMethodCache;
import io.adana.infinite.framework.cache.common.config.aop.CacheAdvisor;
import io.adana.infinite.framework.cache.common.config.aop.CacheInterceptor;
import io.adana.infinite.framework.cache.common.config.provider.ConfigProvider;
import io.adana.infinite.framework.cache.common.core.annotation.config.ConfigMap;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportAware;
import org.springframework.context.annotation.Role;
import org.springframework.core.annotation.AnnotationAttributes;
import org.springframework.core.type.AnnotationMetadata;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-20 9:18
 * @version: 1.0
 */
@Configuration
public class CacheProxyConfiguration<K, V> implements ImportAware, ApplicationContextAware {

    protected AnnotationAttributes enableMethodCache;

    private ApplicationContext applicationContext;

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public ConfigMap<K, V> configMap() {
        return new ConfigMap<>();
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public ConfigProvider<K, V> configProvider() {
        return new ConfigProvider<>();
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }

    @Override
    public void setImportMetadata(AnnotationMetadata importMetadata) {
        this.enableMethodCache = AnnotationAttributes.fromMap(
                importMetadata.getAnnotationAttributes(EnableMethodCache.class.getName(), false));
        if (this.enableMethodCache == null) {
            throw new IllegalArgumentException(
                    "@EnableMethodCache is not present on importing class " + importMetadata.getClassName());
        }
    }

    @Bean(name = CacheAdvisor.CACHE_ADVISOR_BEAN_NAME)
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public CacheAdvisor cacheAdvisor(CacheInterceptor cacheInterceptor) {
        CacheAdvisor advisor = new CacheAdvisor();
        advisor.setAdvice(cacheInterceptor);
        advisor.setBasePackages(this.enableMethodCache.getStringArray("basePackages"));
        advisor.setOrder(this.enableMethodCache.<Integer>getNumber("order"));
        return advisor;
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public CacheInterceptor cacheInterceptor() {
        return new CacheInterceptor<>();
    }
}
