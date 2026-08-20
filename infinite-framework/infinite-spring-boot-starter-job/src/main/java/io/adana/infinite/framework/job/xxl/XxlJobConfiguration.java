package io.adana.infinite.framework.job.xxl;

import com.xxl.job.core.executor.impl.XxlJobSpringExecutor;
import io.adana.infinite.framework.common.utils.IpUtil;
import io.adana.infinite.framework.common.utils.system.SystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.commons.util.InetUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * @author sakura
 * @date 2023-05-14 21:21
 */
@Configuration
@EnableConfigurationProperties(XxlJobProperties.class)
@ComponentScan(basePackageClasses = XxlJobConfiguration.class)
@ConditionalOnProperty(prefix = "infinite.xxl-job", name = "enable", havingValue = "true")
public class XxlJobConfiguration {

    private final XxlJobProperties properties;

    private final InetUtils inetUtils;

    @Autowired
    public XxlJobConfiguration(XxlJobProperties properties, InetUtils inetUtils) {
        this.properties = properties;
        this.inetUtils = inetUtils;
    }

    @Bean
    public XxlJobSpringExecutor xxlJobSpringExecutor() {
        XxlJobSpringExecutor executor = new XxlJobSpringExecutor();
        executor.setAdminAddresses(properties.getAdminAddress());
        executor.setAppname(properties.getAppName());
        // 如果在多网卡环境下，可以使用spring-cloud-common InetUtils获取IP地址
        // 配置文件，或者容器启动变量
        //    spring.cloud.inetutils.preferred-networks: 'xxx.xxx.xxx.'
        String ip =
                IpUtil.isMultiNetworkInterface() || SystemUtil.isContainerEnvironment()
                        ? inetUtils.findFirstNonLoopbackHostInfo().getIpAddress()
                        : properties.getIp();
        executor.setIp(ip);

        executor.setPort(properties.getPort());
        executor.setAccessToken(properties.getAccessToken());
        executor.setLogPath(properties.getLogPath());
        executor.setLogRetentionDays(properties.getLogRetentionDays());
        return executor;
    }

    @Bean
    public XxlJobTenantAdapter xxlJobTenantAdapter() {
        return new XxlJobTenantAdapter();
    }
}
