package io.adana.infinite.common.id.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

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
public class LeafIdConfiguration {


}
