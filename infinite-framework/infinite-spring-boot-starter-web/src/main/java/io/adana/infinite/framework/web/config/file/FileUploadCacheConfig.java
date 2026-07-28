package io.adana.infinite.framework.web.config.file;

import io.adana.infinite.framework.cache.common.config.CacheAutoConfiguration;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.template.QuickJavaConfig;
import java.time.Duration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Auto-configuration for file upload cache backed by the cache framework.
 *
 * <p>Provides the {@code fileUploadCache} bean shared by {@code FileServiceImpl} and {@code
 * SliceUploadTemplate} to store upload progress (FILE_UPLOAD_STATUS / FILE_MD5_KEY).
 *
 * @author stanley
 */
@AutoConfiguration(after = CacheAutoConfiguration.class)
public class FileUploadCacheConfig {

    /**
     * Create the file upload cache instance shared by {@code FileServiceImpl} and {@code
     * SliceUploadTemplate} to store upload progress (FILE_UPLOAD_STATUS / FILE_MD5_KEY).
     *
     * @param cacheManager the cache manager provided by infinite-spring-boot-starter-cache
     * @return {@link Cache}
     */
    @Bean
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public Cache<String, String> fileUploadCache(CacheManager<String, String> cacheManager) {
        return cacheManager.getOrCreateCache(
                QuickJavaConfig.newBuilder("fileUpload").expire(Duration.ofDays(30)).build());
    }
}
