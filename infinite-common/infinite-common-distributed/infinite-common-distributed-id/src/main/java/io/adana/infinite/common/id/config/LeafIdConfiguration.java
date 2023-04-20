package io.adana.infinite.common.id.config;

import io.adana.infinite.common.id.domain.LeafProperties;
import io.adana.infinite.common.middleware.domain.ZookeeperProperties;
import lombok.RequiredArgsConstructor;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

import java.util.Objects;

/**
 * @author sakura
 * @description: leaf分布式id配置类
 * @datetime 2023-01-03 15:53
 * @version: 1.0
 */
@Configuration
@RequiredArgsConstructor
@ComponentScan(basePackages = {"io.adana.infinite.common.id.*"})
@ConditionalOnProperty(value = "leaf.enable", matchIfMissing = true)
public class LeafIdConfiguration implements InitializingBean {

    private final LeafProperties leafProperties;

    private final ZookeeperProperties zkProperties;

    @Override
    public void afterPropertiesSet() throws Exception {
        Objects.requireNonNull(leafProperties, "leaf properties can not load in configuration center");
        Objects.requireNonNull(zkProperties, "zookeepr properties can not load in configuration center");
        // 根据注解类来给对应类的属性动态赋值
        Objects.requireNonNull(leafProperties.getEnable(), "the switch of leaf must to be enabled");
    }
}
