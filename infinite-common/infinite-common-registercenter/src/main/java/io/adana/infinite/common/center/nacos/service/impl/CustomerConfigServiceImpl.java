package io.adana.infinite.common.center.nacos.service.impl;

import com.alibaba.nacos.api.common.Constants;
import com.alibaba.nacos.api.config.listener.Listener;
import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.client.config.filter.impl.ConfigFilterChainManager;
import com.alibaba.nacos.client.config.filter.impl.ConfigRequest;
import com.alibaba.nacos.client.config.filter.impl.ConfigResponse;
import com.alibaba.nacos.client.config.http.HttpAgent;
import com.alibaba.nacos.client.config.http.MetricsHttpAgent;
import com.alibaba.nacos.client.config.http.ServerHttpAgent;
import com.alibaba.nacos.client.config.impl.ClientWorker;
import com.alibaba.nacos.client.config.impl.HttpSimpleClient;
import com.alibaba.nacos.client.config.impl.LocalConfigInfoProcessor;
import com.alibaba.nacos.client.config.utils.ContentUtils;
import com.alibaba.nacos.client.config.utils.ParamUtils;
import com.alibaba.nacos.client.naming.utils.InitUtils;
import io.adana.infinite.common.center.nacos.service.CustomerNacosConfigService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * The function changes to customer service to satisfy the platorm.
 *
 * @author sakura
 * @date 2022-11-03 15:24:00
 */
@Slf4j
public class CustomerConfigServiceImpl implements CustomerNacosConfigService {

    private static final long POST_TIMEOUT = 3000L;

    private final HttpAgent agent;

    private final ClientWorker clientWorker;

    private String namespace;

    private final String encode;

    private final ConfigFilterChainManager manager;

    public CustomerConfigServiceImpl(Properties properties) throws NacosException {
        String encodeStr = properties.getProperty("encode");
        this.encode = StringUtils.isBlank(encodeStr) ? StandardCharsets.UTF_8.name() : encodeStr.trim();

        this.initNamespace(properties);
        this.agent = new MetricsHttpAgent(new ServerHttpAgent(properties));
        this.agent.start();
        this.manager = new ConfigFilterChainManager();
        this.clientWorker = new ClientWorker(this.agent, this.manager, properties);
    }

    private void initNamespace(Properties properties) {
        String namespaceStr = InitUtils.initNamespaceForNaming(properties);
        this.namespace = StringUtils.defaultIfBlank(namespaceStr, StringUtils.EMPTY);
        properties.put("namespace", this.namespace);
    }

    @Override
    public String getConfig(String dataId, String group, long timeoutMs) throws NacosException {
        return this.getConfig(dataId, group, this.namespace, timeoutMs);
    }

    @Override
    public String getConfig(String dataId, String group, String namespace, long timeoutMs) throws NacosException {
        return getConfigInner(namespace, dataId, group, timeoutMs);
    }

    @Override
    public String getConfigAndSignListener(String dataId, String group, String namespace, long timeoutMs, Listener listener) throws NacosException {
        String config = getConfig(dataId, group, namespace, timeoutMs);
        this.clientWorker.addTenantListenersWithContent(dataId, group, config, Collections.singletonList(listener));
        return config;
    }

    @Override
    public String getConfigAndSignListener(String dataId, String group, long timeoutMs, Listener listener) throws NacosException {
        return getConfigAndSignListener(dataId, group, this.namespace, timeoutMs, listener);
    }

    @Override
    public void addListener(String dataId, String group, Listener listener) throws NacosException {
        this.clientWorker.addTenantListeners(dataId, group, Collections.singletonList(listener));
    }

    @Override
    public boolean publishConfig(String dataId, String group, String namespace, String content) throws NacosException {
        return publishConfigInner(namespace, dataId, group, null, null, null,  content);
    }

    @Override
    public boolean publishConfig(String dataId, String group, String content) throws NacosException {
        return publishConfig(dataId, group, this.namespace, content);
    }

    @Override
    public boolean removeConfig(String dataId, String group, String namespace) throws NacosException {
        return removeConfigInner(namespace, dataId, group, null);
    }

    @Override
    public boolean removeConfig(String dataId, String group) throws NacosException {
        return removeConfig(dataId, group, this.namespace);
    }

    @Override
    public void removeListener(String dataId, String group, Listener listener) {
        this.clientWorker.removeTenantListener(dataId, group, listener);
    }

    @Override
    public String getServerStatus() {
        if (this.clientWorker.isHealthServer()) {
            return "UP";
        } else {
            return "DOWN";
        }
    }

    private String getConfigInner(String tenant, String dataId, String group, long timeoutMs) throws NacosException {
        group = null2defaultGroup(group);
        ParamUtils.checkKeyParam(dataId, group);
        ConfigResponse cr = new ConfigResponse();

        cr.setDataId(dataId);
        cr.setTenant(tenant);
        cr.setGroup(group);

        // 优先使用本地配置
        String content = LocalConfigInfoProcessor.getFailover(agent.getName(), dataId, group, tenant);
        if (content != null) {
            log.warn("[{}] [get-config] get failover ok, dataId={}, group={}, tenant={}, config={}", agent.getName(),
                    dataId, group, tenant, ContentUtils.truncateContent(content));
            cr.setContent(content);
            manager.doFilter(null, cr);
            content = cr.getContent();
            return content;
        }

        try {
            String[] ct = clientWorker.getServerConfig(dataId, group, tenant, timeoutMs);
            cr.setContent(ct[0]);

            manager.doFilter(null, cr);
            content = cr.getContent();

            return content;
        } catch (NacosException ioe) {
            if (NacosException.NO_RIGHT == ioe.getErrCode()) {
                throw ioe;
            }
            log.warn("[{}] [get-config] get from server error, dataId={}, group={}, tenant={}, msg={}",
                    agent.getName(), dataId, group, tenant, ioe.toString());
        }

        log.warn("[{}] [get-config] get snapshot ok, dataId={}, group={}, tenant={}, config={}", agent.getName(),
                dataId, group, tenant, ContentUtils.truncateContent(content));
        content = LocalConfigInfoProcessor.getSnapshot(agent.getName(), dataId, group, tenant);
        cr.setContent(content);
        manager.doFilter(null, cr);
        content = cr.getContent();
        return content;
    }

    private String null2defaultGroup(String group) {
        return (null == group) ? Constants.DEFAULT_GROUP : group.trim();
    }

    private boolean removeConfigInner(String tenant, String dataId, String group, String tag) throws NacosException {
        group = null2defaultGroup(group);
        ParamUtils.checkKeyParam(dataId, group);
        String url = Constants.CONFIG_CONTROLLER_PATH;
        List<String> params = new ArrayList<>();
        params.add("dataId");
        params.add(dataId);
        params.add("group");
        params.add(group);
        if (org.apache.commons.lang3.StringUtils.isNotEmpty(tenant)) {
            params.add("tenant");
            params.add(tenant);
        }
        if (org.apache.commons.lang3.StringUtils.isNotEmpty(tag)) {
            params.add("tag");
            params.add(tag);
        }
        HttpSimpleClient.HttpResult result = null;
        try {
            result = agent.httpDelete(url, null, params, encode, POST_TIMEOUT);
        } catch (IOException ioe) {
            log.warn("[remove] error, " + dataId + ", " + group + ", " + tenant + ", msg: " + ioe.toString());
            return false;
        }

        if (HttpURLConnection.HTTP_OK == result.code) {
            log.info("[{}] [remove] ok, dataId={}, group={}, tenant={}", agent.getName(), dataId, group, tenant);
            return true;
        } else if (HttpURLConnection.HTTP_FORBIDDEN == result.code) {
            log.warn("[{}] [remove] error, dataId={}, group={}, tenant={}, code={}, msg={}", agent.getName(), dataId,
                    group, tenant, result.code, result.content);
            throw new NacosException(result.code, result.content);
        } else {
            log.warn("[{}] [remove] error, dataId={}, group={}, tenant={}, code={}, msg={}", agent.getName(), dataId,
                    group, tenant, result.code, result.content);
            return false;
        }
    }

    private boolean publishConfigInner(String tenant, String dataId, String group, String tag, String appName,
                                       String betaIps, String content) throws NacosException {
        group = null2defaultGroup(group);
        ParamUtils.checkParam(dataId, group, content);

        ConfigRequest cr = new ConfigRequest();
        cr.setDataId(dataId);
        cr.setTenant(tenant);
        cr.setGroup(group);
        cr.setContent(content);
        manager.doFilter(cr, null);
        content = cr.getContent();

        String url = Constants.CONFIG_CONTROLLER_PATH;
        List<String> params = new ArrayList<>();
        params.add("dataId");
        params.add(dataId);
        params.add("group");
        params.add(group);
        params.add("content");
        params.add(content);
        if (org.apache.commons.lang3.StringUtils.isNotEmpty(tenant)) {
            params.add("tenant");
            params.add(tenant);
        }
        if (org.apache.commons.lang3.StringUtils.isNotEmpty(appName)) {
            params.add("appName");
            params.add(appName);
        }
        if (org.apache.commons.lang3.StringUtils.isNotEmpty(tag)) {
            params.add("tag");
            params.add(tag);
        }

        List<String> headers = new ArrayList<>();
        if (org.apache.commons.lang3.StringUtils.isNotEmpty(betaIps)) {
            headers.add("betaIps");
            headers.add(betaIps);
        }

        HttpSimpleClient.HttpResult result = null;
        try {
            result = agent.httpPost(url, headers, params, encode, POST_TIMEOUT);
        } catch (IOException ioe) {
            log.warn("[{}] [publish-single] exception, dataId={}, group={}, msg={}", agent.getName(), dataId,
                    group, ioe.toString());
            return false;
        }

        if (HttpURLConnection.HTTP_OK == result.code) {
            log.info("[{}] [publish-single] ok, dataId={}, group={}, tenant={}, config={}", agent.getName(), dataId,
                    group, tenant, ContentUtils.truncateContent(content));
            return true;
        } else if (HttpURLConnection.HTTP_FORBIDDEN == result.code) {
            log.warn("[{}] [publish-single] error, dataId={}, group={}, tenant={}, code={}, msg={}", agent.getName(),
                    dataId, group, tenant, result.code, result.content);
            throw new NacosException(result.code, result.content);
        } else {
            log.warn("[{}] [publish-single] error, dataId={}, group={}, tenant={}, code={}, msg={}", agent.getName(),
                    dataId, group, tenant, result.code, result.content);
            return false;
        }

    }
}
