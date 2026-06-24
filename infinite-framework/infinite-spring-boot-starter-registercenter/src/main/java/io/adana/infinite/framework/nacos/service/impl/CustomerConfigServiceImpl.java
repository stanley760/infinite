package io.adana.infinite.framework.nacos.service.impl;

import static com.alibaba.nacos.api.common.Constants.ALL_PATTERN;

import com.alibaba.nacos.api.PropertyKeyConst;
import com.alibaba.nacos.api.common.Constants;
import com.alibaba.nacos.api.config.ConfigType;
import com.alibaba.nacos.api.config.filter.IConfigFilter;
import com.alibaba.nacos.api.config.listener.FuzzyWatchEventWatcher;
import com.alibaba.nacos.api.config.listener.Listener;
import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.client.config.filter.impl.ConfigFilterChainManager;
import com.alibaba.nacos.client.config.filter.impl.ConfigRequest;
import com.alibaba.nacos.client.config.filter.impl.ConfigResponse;
import com.alibaba.nacos.client.config.impl.*;
import com.alibaba.nacos.client.config.utils.ContentUtils;
import com.alibaba.nacos.client.config.utils.ParamUtils;
import com.alibaba.nacos.client.env.NacosClientProperties;
import com.alibaba.nacos.client.utils.ClientBasicParamUtil;
import com.alibaba.nacos.client.utils.PreInitUtils;
import com.alibaba.nacos.client.utils.ValidatorUtils;
import com.alibaba.nacos.common.utils.StringUtils;
import io.adana.infinite.framework.nacos.service.CustomerNacosConfigService;
import java.util.Collections;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.Future;
import lombok.extern.slf4j.Slf4j;

/**
 * The function changes to customer service to satisfy the platorm.
 *
 * @author sakura
 * @date 2022-11-03 15:24:00
 */
@Slf4j
public class CustomerConfigServiceImpl implements CustomerNacosConfigService {

    private final ClientWorker worker;
    private final ConfigFilterChainManager configFilterChainManager;
    private String namespace;

    public CustomerConfigServiceImpl(Properties properties) throws NacosException {
        PreInitUtils.asyncPreLoadCostComponent();
        final NacosClientProperties clientProperties =
                NacosClientProperties.PROTOTYPE.derive(properties);
        log.info(ClientBasicParamUtil.getInputParameters(clientProperties.asProperties()));
        ValidatorUtils.checkInitParam(clientProperties);

        initNamespace(clientProperties);
        this.configFilterChainManager =
                new ConfigFilterChainManager(clientProperties.asProperties());
        ConfigServerListManager serverListManager = new ConfigServerListManager(clientProperties);
        serverListManager.start();

        this.worker =
                new ClientWorker(
                        this.configFilterChainManager, serverListManager, clientProperties);
    }

    private void initNamespace(NacosClientProperties properties) {
        namespace = ClientBasicParamUtil.parseNamespace(properties);
        properties.setProperty(PropertyKeyConst.NAMESPACE, namespace);
    }

    @Override
    public String getConfig(String dataId, String group, long timeoutMs) throws NacosException {
        return this.getConfig(dataId, group, this.namespace, timeoutMs);
    }

    @Override
    public String getConfig(String dataId, String group, String namespace, long timeoutMs)
            throws NacosException {
        return getConfigInner(namespace, dataId, group, timeoutMs);
    }

    @Override
    public String getConfigAndSignListener(
            String dataId, String group, String namespace, long timeoutMs, Listener listener)
            throws NacosException {
        String config = getConfig(dataId, group, namespace, timeoutMs);
        this.worker.addTenantListenersWithContent(
                dataId, group, config, null, Collections.singletonList(listener));
        return config;
    }

    @Override
    public String getConfigAndSignListener(
            String dataId, String group, long timeoutMs, Listener listener) throws NacosException {
        return getConfigAndSignListener(dataId, group, this.namespace, timeoutMs, listener);
    }

    @Override
    public void addListener(String dataId, String group, Listener listener) throws NacosException {
        this.worker.addTenantListeners(dataId, group, Collections.singletonList(listener));
    }

    @Override
    public boolean publishConfig(
            String dataId, String group, String namespace, String content, String type)
            throws NacosException {
        return publishConfigInner(namespace, dataId, group, null, null, null, content, type, null);
    }

    @Override
    public boolean publishConfigCas(String dataId, String group, String content, String casMd5)
            throws NacosException {
        return publishConfigInner(
                namespace,
                dataId,
                group,
                null,
                null,
                null,
                content,
                ConfigType.getDefaultType().getType(),
                casMd5);
    }

    @Override
    public boolean publishConfigCas(
            String dataId, String group, String content, String casMd5, String type)
            throws NacosException {
        return publishConfigInner(
                namespace, dataId, group, null, null, null, content, type, casMd5);
    }

    @Override
    public boolean publishConfig(String dataId, String group, String content)
            throws NacosException {
        return publishConfig(dataId, group, content, ConfigType.getDefaultType().getType());
    }

    @Override
    public boolean publishConfig(String dataId, String group, String content, String type)
            throws NacosException {
        return publishConfigInner(
                this.namespace, dataId, group, null, null, null, content, type, null);
    }

    @Override
    public boolean removeConfig(String dataId, String group, String namespace)
            throws NacosException {
        return removeConfigInner(namespace, dataId, group, null);
    }

    @Override
    public boolean removeConfig(String dataId, String group) throws NacosException {
        return removeConfig(dataId, group, this.namespace);
    }

    @Override
    public void removeListener(String dataId, String group, Listener listener) {
        this.worker.removeTenantListener(dataId, group, listener);
    }

    @Override
    public String getServerStatus() {
        if (this.worker.isHealthServer()) {
            return "UP";
        } else {
            return "DOWN";
        }
    }

    @Override
    public void addConfigFilter(IConfigFilter iConfigFilter) {
        this.configFilterChainManager.addFilter(iConfigFilter);
    }

    @Override
    public void shutDown() throws NacosException {
        worker.shutdown();
    }

    @Override
    public void fuzzyWatch(String groupNamePattern, FuzzyWatchEventWatcher watcher)
            throws NacosException {
        doAddFuzzyWatch(ALL_PATTERN, groupNamePattern, watcher);
    }

    @Override
    public void fuzzyWatch(
            String dataIdPattern, String groupNamePattern, FuzzyWatchEventWatcher watcher)
            throws NacosException {
        doAddFuzzyWatch(dataIdPattern, groupNamePattern, watcher);
    }

    @Override
    public Future<Set<String>> fuzzyWatchWithGroupKeys(
            String groupNamePattern, FuzzyWatchEventWatcher watcher) throws NacosException {
        return doAddFuzzyWatch(ALL_PATTERN, groupNamePattern, watcher);
    }

    @Override
    public Future<Set<String>> fuzzyWatchWithGroupKeys(
            String dataIdPattern, String groupNamePattern, FuzzyWatchEventWatcher watcher)
            throws NacosException {
        return doAddFuzzyWatch(dataIdPattern, groupNamePattern, watcher);
    }

    private Future<Set<String>> doAddFuzzyWatch(
            String dataIdPattern, String groupNamePattern, FuzzyWatchEventWatcher watcher)
            throws NacosException {
        ConfigFuzzyWatchContext configFuzzyWatchContext =
                worker.addTenantFuzzyWatcher(dataIdPattern, groupNamePattern, watcher);
        return configFuzzyWatchContext.createNewFuture();
    }

    @Override
    public void cancelFuzzyWatch(String groupNamePattern, FuzzyWatchEventWatcher watcher)
            throws NacosException {
        cancelFuzzyWatch(ALL_PATTERN, groupNamePattern, watcher);
    }

    @Override
    public void cancelFuzzyWatch(
            String dataIdPattern, String groupNamePattern, FuzzyWatchEventWatcher watcher)
            throws NacosException {
        doCancelFuzzyWatch(dataIdPattern, groupNamePattern, watcher);
    }

    private void doCancelFuzzyWatch(
            String dataIdPattern, String groupNamePattern, FuzzyWatchEventWatcher watcher)
            throws NacosException {
        if (null == watcher) {
            return;
        }
        worker.removeFuzzyListenListener(dataIdPattern, groupNamePattern, watcher);
    }

    private String getConfigInner(String tenant, String dataId, String group, long timeoutMs)
            throws NacosException {
        group = blank2defaultGroup(group);
        ParamUtils.checkKeyParam(dataId, group);
        ConfigResponse cr = new ConfigResponse();

        cr.setDataId(dataId);
        cr.setTenant(tenant);
        cr.setGroup(group);

        // 优先使用本地配置
        String content =
                LocalConfigInfoProcessor.getFailover(worker.getAgentName(), dataId, group, tenant);
        if (content != null) {
            log.warn(
                    "[{}] [get-config] get failover ok, dataId={}, group={}, tenant={}, config={}",
                    worker.getAgentName(),
                    dataId,
                    group,
                    tenant,
                    ContentUtils.truncateContent(content));
            cr.setContent(content);
            String encryptedDataKey =
                    LocalEncryptedDataKeyProcessor.getEncryptDataKeyFailover(
                            worker.getAgentName(), dataId, group, tenant);
            cr.setEncryptedDataKey(encryptedDataKey);
            configFilterChainManager.doFilter(null, cr);
            content = cr.getContent();
            return content;
        }

        try {
            ConfigResponse response =
                    worker.getServerConfig(dataId, group, tenant, timeoutMs, false);
            cr.setContent(response.getContent());
            cr.setEncryptedDataKey(response.getEncryptedDataKey());
            configFilterChainManager.doFilter(null, cr);
            content = cr.getContent();

            return content;
        } catch (NacosException ioe) {
            if (NacosException.NO_RIGHT == ioe.getErrCode()) {
                throw ioe;
            }
            log.warn(
                    "[{}] [get-config] get from server error, dataId={}, group={}, tenant={}, msg={}",
                    worker.getAgentName(),
                    dataId,
                    group,
                    tenant,
                    ioe.toString());
        }

        log.warn(
                "[{}] [get-config] get snapshot ok, dataId={}, group={}, tenant={}, config={}",
                worker.getAgentName(),
                dataId,
                group,
                tenant,
                ContentUtils.truncateContent(content));
        content =
                LocalConfigInfoProcessor.getSnapshot(worker.getAgentName(), dataId, group, tenant);
        cr.setContent(content);
        String encryptedDataKey =
                LocalEncryptedDataKeyProcessor.getEncryptDataKeyFailover(
                        worker.getAgentName(), dataId, group, tenant);
        cr.setEncryptedDataKey(encryptedDataKey);
        configFilterChainManager.doFilter(null, cr);
        content = cr.getContent();
        return content;
    }

    private String blank2defaultGroup(String group) {
        return (StringUtils.isBlank(group)) ? Constants.DEFAULT_GROUP : group.trim();
    }

    private boolean removeConfigInner(String tenant, String dataId, String group, String tag)
            throws NacosException {
        group = blank2defaultGroup(group);
        ParamUtils.checkKeyParam(dataId, group);
        return worker.removeConfig(dataId, group, tenant, tag);
    }

    private boolean publishConfigInner(
            String tenant,
            String dataId,
            String group,
            String tag,
            String appName,
            String betaIps,
            String content,
            String type,
            String casMd5)
            throws NacosException {
        group = blank2defaultGroup(group);
        ParamUtils.checkParam(dataId, group, content);

        ConfigRequest cr = new ConfigRequest();
        cr.setDataId(dataId);
        cr.setTenant(tenant);
        cr.setGroup(group);
        cr.setContent(content);
        configFilterChainManager.doFilter(cr, null);
        content = cr.getContent();
        String encryptedDataKey = (String) cr.getParameter("encryptedDataKey");

        return worker.publishConfig(
                dataId,
                group,
                tenant,
                appName,
                tag,
                betaIps,
                content,
                encryptedDataKey,
                casMd5,
                type);
    }
}
