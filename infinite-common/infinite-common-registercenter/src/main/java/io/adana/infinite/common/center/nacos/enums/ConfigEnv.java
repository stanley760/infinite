package io.adana.infinite.common.center.nacos.enums;

import io.adana.infinite.common.center.nacos.domain.CustomerNacosConfigProperties.Config;

/**
 * @author sakura
 * @date 2022-08-01 12:00
 */
public interface ConfigEnv {

    /**
     * get a extend configuration file with the pattern of which is
     * yaml, property etc.
     *
     * @return {@link Config}
     */
    Config getExtendConfig();

    /**
     * get a shared config file such as the description of the method
     * which names getExtendConfig {@see getExtendConfig()}
     *
     * @return {@link Config}
     */
    Config getSharedConfig();
}
