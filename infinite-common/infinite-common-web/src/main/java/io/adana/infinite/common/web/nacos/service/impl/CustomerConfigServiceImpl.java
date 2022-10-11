package io.adana.infinite.common.web.nacos.service.impl;

import com.alibaba.nacos.api.config.listener.Listener;
import com.alibaba.nacos.api.exception.NacosException;
import io.adana.infinite.common.web.nacos.service.CustomerConfigService;

/**
 *
 */
public class CustomerConfigServiceImpl implements CustomerConfigService {
    @Override
    public String getConfig(String dataId, String group, long timeoutMs) throws NacosException {
        return null;
    }

    @Override
    public String getConfigAndSignListener(String dataId, String group, long timeoutMs, Listener listener) throws NacosException {
        return null;
    }

    @Override
    public void addListener(String dataId, String group, Listener listener) throws NacosException {

    }

    @Override
    public boolean publishConfig(String dataId, String group, String content) throws NacosException {
        return false;
    }

    @Override
    public boolean removeConfig(String dataId, String group) throws NacosException {
        return false;
    }

    @Override
    public void removeListener(String dataId, String group, Listener listener) {

    }

    @Override
    public String getServerStatus() {
        return null;
    }
}
