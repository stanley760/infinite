package io.adana.infinite.framework.nacos.service;

import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.config.listener.Listener;
import com.alibaba.nacos.api.exception.NacosException;

/**
 * @author sakura
 * @date 2022-11-03 16:00
 */
public interface CustomerNacosConfigService extends ConfigService {

    String getConfig(String dataId, String group, String namespace, long timeoutMs)
            throws NacosException;

    String getConfigAndSignListener(
            String dataId, String group, String namespace, long timeoutMs, Listener listener)
            throws NacosException;

    boolean publishConfig(
            String dataId, String group, String namespace, String content, String type)
            throws NacosException;

    boolean removeConfig(String dataId, String group, String namespace) throws NacosException;
}
