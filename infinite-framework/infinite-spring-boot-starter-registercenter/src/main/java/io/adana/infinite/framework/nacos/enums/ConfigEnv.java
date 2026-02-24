package io.adana.infinite.framework.nacos.enums;

import io.adana.infinite.framework.nacos.domain.CustomerNacosConfigProperties;

/**
 * @author sakura
 * @date 2022-08-01 12:00
 */
public interface ConfigEnv {

    /**
     * get a extend configuration file with the pattern of which is
     * yaml, property etc.
     *
     * @return {@link CustomerNacosConfigProperties.Config}
     */
    CustomerNacosConfigProperties.Config getExtendConfig();

    /**
     * get a shared config file such as the description of the method
     * which names getExtendConfig {@see getExtendConfig()}
     *
     * @return {@link CustomerNacosConfigProperties.Config}
     */
    CustomerNacosConfigProperties.Config getSharedConfig();
}
