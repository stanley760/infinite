package io.adana.infinite.framework.nacos.util;


import io.adana.infinite.framework.nacos.domain.CustomerNacosConfigProperties;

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
     * @return {@link CustomerNacosConfigProperties.Config}
     */
    public static CustomerNacosConfigProperties.Config create() {
        return new CustomerNacosConfigProperties.Config();
    }

    /**
     * make a instance
     *
     * @param dataId the parameter
     * @return {@link CustomerNacosConfigProperties.Config}
     */
    public static CustomerNacosConfigProperties.Config create(String dataId) {
        return create()
                .dataId(dataId);
    }

    public static CustomerNacosConfigProperties.Config create(String dataId, String group) {
        return create()
                .dataId(dataId)
                .group(group);
    }

    public static CustomerNacosConfigProperties.Config create(String dataId, String group, String namespace) {
        return create()
                .dataId(dataId)
                .group(group)
                .namespace(namespace);
    }

    public static CustomerNacosConfigProperties.Config create(String dataId, String group, String namespace, Boolean refresh) {
        return create()
                .dataId(dataId)
                .group(group)
                .namespace(namespace)
                .refresh(refresh);
    }
}
