package io.adana.infinite.common.web.nacos.client;

import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.cloud.nacos.NacosConfigProperties;
import com.alibaba.cloud.nacos.client.NacosPropertySourceLocator;
import com.alibaba.cloud.nacos.refresh.NacosContextRefresher;
import io.adana.infinite.common.web.domain.consts.SymbolConstant;
import io.adana.infinite.common.web.nacos.domain.CustomerNacosConfigProperties;
import io.adana.infinite.common.web.nacos.repository.CustomerNacosPropertySourceRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.env.CompositePropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.util.CollectionUtils;

import java.util.Arrays;
import java.util.List;

/**
 * @author sakura
 */
@Slf4j
public abstract class AbstractNacosPropertySourceLocator extends NacosPropertySourceLocator {

    protected CustomerNacosPropertySourceBuilder nacosPropertySourceBuilder;

    protected CustomerNacosConfigProperties customerNacosConfigProperties;

    protected AbstractNacosPropertySourceLocator(CustomerNacosConfigProperties customerNacosConfigProperties, NacosConfigManager nacosConfigManager) {
        super(nacosConfigManager);
        this.customerNacosConfigProperties = customerNacosConfigProperties;

        // load the file of common configuration and microservice configuration,
        // and do something about initializing processes.
        this.customerNacosConfigProperties.envConfigInit();
    }

    protected AbstractNacosPropertySourceLocator(CustomerNacosConfigProperties customerNacosConfigProperties, NacosConfigProperties nacosConfigProperties) {
        super(new NacosConfigManager(nacosConfigProperties));
        this.customerNacosConfigProperties = customerNacosConfigProperties;
        this.customerNacosConfigProperties.envConfigInit();
    }

    /**
     * load shared configuration.
     * @param compositePropertySource Composite {@link PropertySource} implementation that iterates over a set of
     * {@link PropertySource} instances.
     */
    protected void loadSharedConfigurationCopy(
            CompositePropertySource compositePropertySource) {
        List<CustomerNacosConfigProperties.Config> sharedConfigs = customerNacosConfigProperties
                .getSharedConfigs();
        if (!CollectionUtils.isEmpty(sharedConfigs)) {

            checkConfigurationCopy(sharedConfigs, "shared-configs");
            loadNacosConfigurationCopy(compositePropertySource, sharedConfigs);
        }
    }

    /**
     * load extensional configuration.
     */
    protected void loadExtConfigurationCopy(CompositePropertySource compositePropertySource) {
        List<CustomerNacosConfigProperties.Config> extConfigs = customerNacosConfigProperties
                .getExtConfigs();
        if (!CollectionUtils.isEmpty(extConfigs)) {
            checkConfigurationCopy(extConfigs, "extension-configs");
            loadNacosConfigurationCopy(compositePropertySource, extConfigs);
        }
    }

    private void loadNacosConfigurationCopy(final CompositePropertySource composite,
                                        List<CustomerNacosConfigProperties.Config> configs) {
        for (CustomerNacosConfigProperties.Config config : configs) {
            String dataId = config.getDataId();
            String fileExtension = dataId.substring(dataId.lastIndexOf(SymbolConstant.SYMBOL_DOT) + 1);
            String group = config.getGroup();
            String namespace = config.getNamespace();
            namespace = StringUtils.isBlank(namespace) ? customerNacosConfigProperties.getNamespace() : namespace;
            // ovrride the Config's property which is namespace.
            config.namespace(namespace);
            loadNacosDataIfPresentCopy(composite, dataId, group, namespace, fileExtension,
                    config.isRefresh());
        }
    }

    private void checkConfigurationCopy(List<CustomerNacosConfigProperties.Config> configs,
                                    String tips) {
        String[] dataIds = new String[configs.size()];
        for (int i = 0; i < configs.size(); i++) {
            String dataId = configs.get(i).getDataId();
            if (dataId == null || dataId.trim().length() == 0) {
                throw new IllegalStateException(String.format(
                        "the [ spring.cloud.nacos.config.%s[%s] ] must give a dataId",
                        tips, i));
            }
            dataIds[i] = dataId;
        }
        // Just decide that the current dataId must have a suffix
        checkDataIdFileExtension(dataIds);
    }

    protected static void checkDataIdFileExtension(String[] dataIdArray) {
        StringBuilder stringBuilder = new StringBuilder();

        List<String> extensionName = Arrays.asList("properties", "yaml", "yml");

        for (String s : dataIdArray) {
            boolean isLegal = false;

            for (String fileExtension : extensionName) {
                if (s.contains(fileExtension)) {
                    isLegal = true;
                    break;
                }
            }

            if (!isLegal) {
                stringBuilder.append(s).append(",");
            }
        }

        if (stringBuilder.length() > 0) {
            String result = stringBuilder.substring(0, stringBuilder.length() - 1);
            throw new IllegalStateException(String.format("[%s] must contains file extension with properties|yaml|yml", result));
        }
    }

    private void loadNacosDataIfPresentCopy(final CompositePropertySource composite,
                                        final String dataId, final String group, String namespace, String fileExtension,
                                        boolean isRefreshable) {
        if (null == dataId || dataId.trim().length() < 1) {
            return;
        }
        if (null == group || group.trim().length() < 1) {
            return;
        }
        CustomerNacosPropertySource propertySource = this.loadNacosPropertySourceCopy(dataId, group, namespace,
                fileExtension, isRefreshable);
        this.addFirstPropertySource(composite, propertySource, false);
    }

    private CustomerNacosPropertySource loadNacosPropertySourceCopy(final String dataId,
                                                        final String group,String namespace, String fileExtension, boolean isRefreshable) {
        if ((NacosContextRefresher.getRefreshCount() != 0) && (!isRefreshable)) {
            return CustomerNacosPropertySourceRepository.getNacosPropertySource(dataId,
                    group);
        }
        return nacosPropertySourceBuilder.build(dataId, group, namespace, fileExtension,
                isRefreshable);
    }

    /**
     * Add the nacos configuration to the first place and maybe ignore the empty
     * configuration.
     */
    private void addFirstPropertySource(final CompositePropertySource composite,
                                        CustomerNacosPropertySource nacosPropertySource, boolean ignoreEmpty) {
        if (null == nacosPropertySource || null == composite) {
            return;
        }
        if (ignoreEmpty && nacosPropertySource.getSource().isEmpty()) {
            return;
        }
        composite.addFirstPropertySource(nacosPropertySource);
    }
}
