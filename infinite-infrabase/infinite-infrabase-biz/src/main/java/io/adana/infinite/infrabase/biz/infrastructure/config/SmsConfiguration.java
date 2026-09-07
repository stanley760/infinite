package io.adana.infinite.infrabase.biz.infrastructure.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 短信配置注册
 *
 * @author stanley
 */
@Configuration
@EnableConfigurationProperties(SmsProperties.class)
public class SmsConfiguration {}
