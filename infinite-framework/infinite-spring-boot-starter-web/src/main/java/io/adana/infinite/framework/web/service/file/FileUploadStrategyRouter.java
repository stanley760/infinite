package io.adana.infinite.framework.web.service.file;

import io.adana.infinite.framework.web.domain.enums.UploadMode;
import io.adana.infinite.framework.web.template.SliceUploadTemplate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * 分片上传策略路由器
 *
 * <p>替代原 {@code FileUploadContext}（org.reflections 全包扫描 + SpringContextUtil 运行时取 Bean）： Spring
 * 构造器注入所有 {@code SliceUploadTemplate} 实现， 按 {@link UploadMode} 建立 {@code EnumMap} 索引，路由为 O(1)
 * 数组访问，零反射。
 *
 * <p>新增上传模式：实现 {@code SliceUploadTemplate}，构造器传入对应 {@code UploadMode}， 以 {@code @Bean} 或
 * {@code @Component} 注册后即被自动纳入路由。注意：自定义策略依赖 {@code FilePathUtil} 等基础 Bean， 仅应在 {@code
 * infinite.file.enable=true} 时注册（建议同样标注该条件）。
 *
 * @author stanley
 */
@Slf4j
public class FileUploadStrategyRouter {

    private final Map<UploadMode, SliceUploadTemplate> strategyMap;

    public FileUploadStrategyRouter(List<SliceUploadTemplate> templates) {
        Map<UploadMode, SliceUploadTemplate> map = new EnumMap<>(UploadMode.class);
        for (SliceUploadTemplate template : templates) {
            SliceUploadTemplate previous = map.put(template.getMode(), template);
            if (previous != null) {
                throw new IllegalStateException(
                        "duplicate UploadMode strategy: "
                                + template.getMode()
                                + " -> ["
                                + previous.getClass().getName()
                                + ", "
                                + template.getClass().getName()
                                + "]");
            }
        }
        this.strategyMap = map;
        log.info(
                "FileUploadStrategyRouter initialized, strategies = {}",
                map.keySet().stream()
                        .map(mode -> mode + " -> " + map.get(mode).getClass().getSimpleName())
                        .toList());
    }

    /**
     * 按上传模式获取策略实现
     *
     * @param mode 上传模式
     * @return 对应的分片上传策略
     * @throws IllegalArgumentException 模式未注册任何策略
     */
    public SliceUploadTemplate get(UploadMode mode) {
        SliceUploadTemplate strategy = strategyMap.get(mode);
        if (strategy == null) {
            throw new IllegalArgumentException(
                    "upload mode: " + mode + " can not found strategy, please checked");
        }
        return strategy;
    }
}
