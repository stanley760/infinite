package io.adana.infinite.common.center.nacos.util;


import io.adana.infinite.common.center.nacos.domain.CustomerNacosConfigProperties.Config;

/**
 * @author sakura
 * @date 2022-08-21 00:00
 */
public class NacosUtil {

    private NacosUtil() {
    }

    /**
     * get a instance of DefinedNacosConfigProperties.Config
     *
     * @return {@link Config}
     */
    public static Config create() {
        return new Config();
    }

    /**
     * make a instance
     *
     * @param dataId the parameter
     * @return {@link io.adana.infinite.common.center.nacos.domain.CustomerNacosConfigProperties.Config}
     */
    public static Config create(String dataId) {
        return create()
                .dataId(dataId);
    }

    public static Config create(String dataId, String group) {
        return create()
                .dataId(dataId)
                .group(group);
    }

    public static Config create(String dataId, String group, String namespace) {
        return create()
                .dataId(dataId)
                .group(group)
                .namespace(namespace);
    }

    public static Config create(String dataId, String group,String namespace, Boolean refresh) {
        return create()
                .dataId(dataId)
                .group(group)
                .namespace(namespace)
                .refresh(refresh);
    }
}
