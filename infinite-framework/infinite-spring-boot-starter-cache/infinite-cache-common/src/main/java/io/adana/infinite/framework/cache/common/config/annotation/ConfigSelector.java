package io.adana.infinite.framework.cache.common.config.annotation;

import io.adana.infinite.framework.cache.common.config.CacheAspectConfiguration;
import io.adana.infinite.framework.cache.common.config.CacheProxyConfiguration;
import org.springframework.context.annotation.AdviceMode;
import org.springframework.context.annotation.AdviceModeImportSelector;
import org.springframework.context.annotation.AutoProxyRegistrar;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-20 9:27
 * @version: 1.0
 */
public class ConfigSelector extends AdviceModeImportSelector<EnableMethodCache> {

    @Override
    protected String[] selectImports(AdviceMode adviceMode) {
        return switch (adviceMode) {
            case PROXY -> getProxyImports();
            case ASPECTJ -> getAspectJImports();
            default -> throw new IllegalArgumentException("Unsupported AdviceMode: " + adviceMode);
        };
    }

    private String[] getProxyImports() {
        return new String[] {
                AutoProxyRegistrar.class.getName(),
                CacheProxyConfiguration.class.getName()
        };
    }

    private String[] getAspectJImports() {
        // 如果将来支持 AspectJ 模式，可以在这里添加相应的配置
        return new String[]{CacheAspectConfiguration.class.getName()};
    }
}
