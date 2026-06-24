package io.adana.infinite.framework.cache.config;

import io.adana.infinite.framework.cache.annotation.EnableMethodCache;
import org.springframework.context.annotation.AdviceMode;
import org.springframework.context.annotation.AdviceModeImportSelector;
import org.springframework.context.annotation.AutoProxyRegistrar;

/**
 * @author stanley
 * @description:
 * @date 2025-06-20 9:27
 * @version 1.0
 */
public class ConfigSelector extends AdviceModeImportSelector<EnableMethodCache> {

    @Override
    protected String[] selectImports(AdviceMode adviceMode) {
        return switch (adviceMode) {
            case PROXY ->
                    new String[] {
                        AutoProxyRegistrar.class.getName(), CacheProxyConfiguration.class.getName()
                    };
            case ASPECTJ -> new String[] {CacheAspectConfiguration.class.getName()};
        };
    }
}
