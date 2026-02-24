package io.adana.infinite.framework.web.context;

import io.adana.infinite.framework.web.annotation.StrategyHandleType;
import io.adana.infinite.framework.web.domain.dto.FileUploadDTO;
import io.adana.infinite.framework.web.domain.dto.FileUploadRequestDTO;
import io.adana.infinite.framework.web.domain.enums.UploadMode;
import io.adana.infinite.framework.web.service.strategy.StrategyBizHandleService;
import io.adana.infinite.framework.web.utils.SpringContextUtil;
import org.apache.dubbo.common.utils.CollectionUtils;
import org.reflections.Reflections;
import org.springframework.util.Assert;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author ywb
 * @description:
 * @datetime 2025-02-28 16:58
 * @version: 1.0
 */
@SuppressWarnings("unchecked")
public enum FileUploadContext {
    INSTANCE;

    private static final String PACKAGE_NAME = "io.adana.infinite";

    private Map<String, Class<StrategyBizHandleService<FileUploadRequestDTO, FileUploadDTO>>> uploadStrategyMap
            = new ConcurrentHashMap<>();


    public void init() {
        Reflections reflections = new Reflections(PACKAGE_NAME);
        Set<Class<?>> clzSet = reflections.getTypesAnnotatedWith(StrategyHandleType.class);
        if (CollectionUtils.isNotEmpty(clzSet)) {
            for (Class<?> clz : clzSet) {
                StrategyHandleType annotation = clz.getAnnotation(StrategyHandleType.class);
                uploadStrategyMap.put(annotation.value(), (Class<StrategyBizHandleService<FileUploadRequestDTO, FileUploadDTO>>) clz);
            }
        }
    }

    public StrategyBizHandleService<FileUploadRequestDTO, FileUploadDTO> getInstance(String value) {
        Class<StrategyBizHandleService<FileUploadRequestDTO, FileUploadDTO>> classes = uploadStrategyMap.get(value);
        Assert.notNull(classes, "mode:" + value + "can not found class,please checked");
        return SpringContextUtil.getBean(classes);

    }

}
