package io.adana.infinite.framework.job.elastic;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy;
import ch.qos.logback.core.util.FileSize;
import java.util.Map;
import java.util.Objects;
import javax.sql.DataSource;
import org.apache.commons.lang3.StringUtils;
import org.apache.shardingsphere.elasticjob.reg.zookeeper.ZookeeperConfiguration;
import org.apache.shardingsphere.elasticjob.reg.zookeeper.ZookeeperRegistryCenter;
import org.apache.shardingsphere.elasticjob.simple.job.SimpleJob;
import org.apache.shardingsphere.elasticjob.tracing.api.TracingConfiguration;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * ElasticJobConfig
 *
 * @author sakura
 * @version 1.1
 * @date 2020-12-12 19:00
 */
@ComponentScan(basePackageClasses = ElasticJobConfig.class)
@Configuration
@ConditionalOnProperty(prefix = "infinite.elastic.job", name = "enable", havingValue = "true")
public class ElasticJobConfig implements InitializingBean {

    private final ElasticJobProperties<?> jobProperties;

    private final ApplicationContext ctx;

    @Autowired
    public ElasticJobConfig(ElasticJobProperties<?> jobProperties, ApplicationContext ctx) {
        this.ctx = ctx;
        this.jobProperties = jobProperties;
    }

    @Bean
    public ZookeeperRegistryCenter zookeeperRegistryCenter() {
        ZookeeperConfiguration zkConfig =
                new ZookeeperConfiguration(
                        jobProperties.getZkServerNode(), jobProperties.getZkServerNamespace());
        zkConfig.setBaseSleepTimeMilliseconds(jobProperties.getBaseSleepTimeMills());
        zkConfig.setMaxRetries(jobProperties.getMaxRetries());
        zkConfig.setDigest(jobProperties.getDigest());
        zkConfig.setConnectionTimeoutMilliseconds(jobProperties.getConnectTimeoutMills());
        zkConfig.setSessionTimeoutMilliseconds(jobProperties.getSessionTimeoutMills());
        ZookeeperRegistryCenter zkCenter = new ZookeeperRegistryCenter(zkConfig);
        zkCenter.init();
        return zkCenter;
    }

    @Bean
    public ElasticJobService elasticJobService() {
        return new ElasticJobService(zookeeperRegistryCenter(), ctx);
    }

    @Bean
    public ElasticJobTenantAdapter elasticJobTenantAdapter() {
        return new ElasticJobTenantAdapter();
    }

    @Bean
    @ConditionalOnProperty(prefix = "infinite.elastic.job", name = "type", havingValue = "log")
    public TracingConfiguration<Void> jobEventLogConfiguration() {
        // 日志模式使用空配置，实际通过 SLF4J 输出
        configureJobLogger();
        return new TracingConfiguration<>("LOG", null);
    }

    private void configureJobLogger() {
        // 获取 LoggerContext
        LoggerContext loggerContext = (LoggerContext) LoggerFactory.getILoggerFactory();

        // 创建 RollingFileAppender
        RollingFileAppender<ILoggingEvent> appender = new RollingFileAppender<>();
        appender.setContext(loggerContext);
        appender.setName("ELASTIC_JOB_FILE");
        appender.setFile("logs/elastic-job.log");

        // 配置滚动策略
        SizeAndTimeBasedRollingPolicy<ILoggingEvent> policy = new SizeAndTimeBasedRollingPolicy<>();
        policy.setContext(loggerContext);
        policy.setParent(appender);
        policy.setFileNamePattern("logs/elastic-job-%d{yyyy-MM-dd}-%i.log");
        policy.setMaxFileSize(FileSize.valueOf("10MB"));
        policy.setMaxHistory(30);
        policy.setTotalSizeCap(FileSize.valueOf("1GB"));
        policy.start();

        // 配置编码器
        PatternLayoutEncoder encoder = new PatternLayoutEncoder();
        encoder.setContext(loggerContext);
        encoder.setPattern("%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n");
        encoder.start();

        // 设置 appender 属性
        appender.setRollingPolicy(policy);
        appender.setEncoder(encoder);
        appender.start();

        // 配置 ElasticJob 事件追踪日志
        Logger tracingLogger =
                loggerContext.getLogger("org.apache.shardingsphere.elasticjob.tracing");
        tracingLogger.setAdditive(false);
        tracingLogger.setLevel(Level.INFO);
        tracingLogger.addAppender(appender);

        // 配置作业执行日志
        Logger jobLogger = loggerContext.getLogger("io.adana.infinite.framework.elastic.job");
        jobLogger.setAdditive(false);
        jobLogger.setLevel(Level.INFO);
        jobLogger.addAppender(appender);
    }

    @Bean
    @ConditionalOnProperty(prefix = "infinite.elastic.job", name = "type", havingValue = "rdb")
    public TracingConfiguration<DataSource> jobEventRdbConfiguration(
            @Autowired DataSource dataSource) {
        return new TracingConfiguration<>("RDB", dataSource);
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        Objects.requireNonNull(
                jobProperties.getZkServerNode(), "ZooKeeper server IP list can not be null.");
        Objects.requireNonNull(
                jobProperties.getZkServerNamespace(), "ZooKeeper namespace can not be null.");
        Map<String, SimpleJob> simpleJobMap = ctx.getBeansOfType(SimpleJob.class);
        for (Map.Entry<String, SimpleJob> jobEntry : simpleJobMap.entrySet()) {
            SimpleJob job = jobEntry.getValue();
            InfiniteElasticJob annotation = job.getClass().getAnnotation(InfiniteElasticJob.class);
            if (Objects.nonNull(annotation)) {
                String jobName =
                        StringUtils.defaultIfBlank(annotation.jobName(), job.getClass().getName());
                elasticJobService()
                        .createJob(
                                job,
                                jobName,
                                annotation.cron(),
                                annotation.shardingTotalCount(),
                                annotation.shardingItemParameters(),
                                annotation.misfire(),
                                annotation.failover(),
                                annotation.jobParameter(),
                                annotation.description(),
                                annotation.monitorExecution(),
                                annotation.disabled(),
                                annotation.overwrite(),
                                annotation.jobShardingStrategyType(),
                                annotation.jobExecutorServiceHandlerType(),
                                annotation.jobErrorHandlerType(),
                                annotation.maxTimeDiffSeconds(),
                                annotation.reconcileIntervalMinutes(),
                                jobProperties.getZkServerNode(),
                                jobProperties.getZkServerNamespace());
            }
        }
    }
}
