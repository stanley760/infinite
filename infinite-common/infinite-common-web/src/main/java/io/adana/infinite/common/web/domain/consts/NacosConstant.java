package io.adana.infinite.common.web.domain.consts;

import com.alibaba.nacos.api.PropertyKeyConst;

public class NacosConstant extends PropertyKeyConst {

    public static final String CLOUD_NACOS_CONFIG_PREFIX = "spring.cloud.nacos.config";

    public static final String NACOS = "nacos";

    private NacosConstant() {
        // nothing
    }
}
