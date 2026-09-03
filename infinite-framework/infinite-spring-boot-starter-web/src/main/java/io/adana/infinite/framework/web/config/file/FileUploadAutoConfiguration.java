package io.adana.infinite.framework.web.config.file;

import io.adana.infinite.framework.cache.common.config.CacheAutoConfiguration;
import io.adana.infinite.framework.cache.core.manager.CacheManager;
import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.cache.core.template.QuickJavaConfig;
import io.adana.infinite.framework.web.domain.po.FileUploadProperties;
import io.adana.infinite.framework.web.service.file.FileService;
import io.adana.infinite.framework.web.service.file.FileUploadStrategyRouter;
import io.adana.infinite.framework.web.service.file.impl.FileServiceImpl;
import io.adana.infinite.framework.web.strategy.file.MappedByteBufferStrategy;
import io.adana.infinite.framework.web.strategy.file.RandomFileUploadStrategy;
import io.adana.infinite.framework.web.template.SliceUploadTemplate;
import io.adana.infinite.framework.web.utils.FilePathUtil;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

/**
 * 文件上传子系统统一装配入口。
 *
 * <p>由总开关 {@code infinite.file.enable}（默认关闭）控制：未开启时不装配任何文件上传相关 Bean， 引入本 starter
 * 的应用启动不受影响；开启后各参数均为可选，未配置项使用 {@link FileUploadProperties} 中的默认值。
 *
 * <p>除 {@code fileUploadCache} 外的所有 Bean 均带 {@code @ConditionalOnMissingBean}，业务侧可按类型 自行覆盖默认实现。
 *
 * @author stanley
 */
@AutoConfiguration(after = CacheAutoConfiguration.class)
@ConditionalOnProperty(value = "infinite.file.enable", havingValue = "true")
public class FileUploadAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public FilePathUtil filePathUtil(FileUploadProperties properties) {
        return new FilePathUtil(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public RandomFileUploadStrategy randomFileUploadStrategy(
            FilePathUtil filePathUtil, FileUploadProperties properties) {
        return new RandomFileUploadStrategy(filePathUtil, properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public MappedByteBufferStrategy mappedByteBufferStrategy(
            FilePathUtil filePathUtil, FileUploadProperties properties) {
        return new MappedByteBufferStrategy(filePathUtil, properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public FileUploadStrategyRouter fileUploadStrategyRouter(List<SliceUploadTemplate> templates) {
        return new FileUploadStrategyRouter(templates);
    }

    /** 上传进度缓存（FILE_UPLOAD_STATUS / FILE_MD5_KEY），依赖缓存框架的 CacheManager */
    @Bean
    public Cache<String, String> fileUploadCache(CacheManager<String, String> cacheManager) {
        return cacheManager.getOrCreateCache(
                QuickJavaConfig.newBuilder("fileUpload").expire(Duration.ofDays(30)).build());
    }

    @Bean
    @ConditionalOnMissingBean(FileService.class)
    public FileService fileService(
            @Qualifier("fileUploadCache") Cache<String, String> cache,
            FilePathUtil filePathUtil,
            FileUploadStrategyRouter uploadStrategyRouter,
            FileUploadProperties properties) {
        return new FileServiceImpl(cache, filePathUtil, uploadStrategyRouter, properties);
    }
}
