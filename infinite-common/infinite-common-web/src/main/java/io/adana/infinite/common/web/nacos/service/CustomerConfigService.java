package io.adana.infinite.common.web.nacos.service;

import com.alibaba.nacos.api.config.listener.Listener;
import com.alibaba.nacos.api.exception.NacosException;

public interface CustomerConfigService {

    public String getConfig(String dataId, String group, long timeoutMs) throws NacosException;

    public String getConfigAndSignListener(String dataId, String group, long timeoutMs, Listener listener) throws NacosException;


    public void addListener(String dataId, String group, Listener listener) throws NacosException;


    public boolean publishConfig(String dataId, String group, String content) throws NacosException;


    public boolean removeConfig(String dataId, String group) throws NacosException;


    public void removeListener(String dataId, String group, Listener listener);

    public String getServerStatus();
}
