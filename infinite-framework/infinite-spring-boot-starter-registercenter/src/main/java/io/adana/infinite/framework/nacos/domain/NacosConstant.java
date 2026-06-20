package io.adana.infinite.framework.nacos.domain;

import com.alibaba.nacos.api.PropertyKeyConst;

public class NacosConstant extends PropertyKeyConst {

    public static final String CLOUD_NACOS_CONFIG_PREFIX = "spring.cloud.nacos.config";

    public static final String NACOS = "nacos";

    public static final String PROJECT_COMMON_NAME = "infinite";

    /**
     * Default Nacos group.
     */
    public static final String DEFAULT_GROUP = "DEFAULT_GROUP";

    /**
     * system's configuration file for microservice.
     */
    public static final String COMMON_EXT_CONFIG_NAME = "infinite-microservice.yml";

    /**
     * system's common configuration file.
     */
    public static final String COMMON_SHARED_CONFIG_NAME = "infinite-common.yml";

    /**
     * development environment.
     */
    public static final String ENV_DEV = "dev";

    /**
     * testing environment.
     */
    public static final String ENV_TEST = "test";

    /**
     * production environment.
     */
    public static final String ENV_PROD = "prod";

    /**
     * system errors.
     */
    public static final int SERVER_ERROR_CODE = 9999;

    private NacosConstant() {
        // nothing
    }
}
