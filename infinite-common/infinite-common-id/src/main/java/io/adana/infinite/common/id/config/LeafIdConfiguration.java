package io.adana.infinite.common.id.config;

import io.adana.infinite.common.id.domain.LeafProperties;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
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
@ComponentScan(basePackages = {"io.adana.infinite.common.id.*"})
@ConditionalOnProperty(value = "leaf.enable", matchIfMissing = true)
public class LeafIdConfiguration implements InitializingBean {

    private final LeafProperties leafProperties;

    private final ApplicationContext ctx;

    @Autowired
    public LeafIdConfiguration(LeafProperties leafProperties, ApplicationContext ctx) {
        this.leafProperties = leafProperties;
        this.ctx = ctx;
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        // 根据注解类来给对应类的属性动态赋值
        Objects.requireNonNull(leafProperties.getSegmentEnable() || leafProperties.getSnowflakeEnable(),
                "the model must be choosed to open the one which is segment or snowflake.");
    }
}
