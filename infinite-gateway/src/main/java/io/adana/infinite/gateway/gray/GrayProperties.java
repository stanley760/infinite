package io.adana.infinite.gateway.gray;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 灰度规则配置项 */
@Data
@Component
@ConfigurationProperties(prefix = "infinite.gray")
public class GrayProperties {

    /** 是否启用灰度规则引擎（false 时退回仅 header 驱动的既有行为） */
    private boolean enabled = true;

    /** Nacos 灰度规则 dataId */
    private String dataId = "infinite-gateway-gray-rules";

    /** Nacos 灰度规则 group */
    private String group = "DEFAULT_GROUP";
}
