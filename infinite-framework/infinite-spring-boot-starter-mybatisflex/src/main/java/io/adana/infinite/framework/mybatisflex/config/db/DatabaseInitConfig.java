package io.adana.infinite.framework.mybatisflex.config.db;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.sql.DataSource;

import io.adana.infinite.framework.mybatisflex.domain.DatabaseInitializerProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * @author ywb
 * @version 1.0
 * @description: 数据库初始化配置类 自动扫描并执行各个模块 resources 目录下的 SQL 脚本
 *     <p>核心特性： - 只在第一次启动时执行 SQL 脚本 - 通过数据库表记录已执行的脚本，避免重复执行 - 支持脚本内容变更检测 - 不会清空已有数据
 * @date 2024-03-25 14:00
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(DatabaseInitializerProperties.class)
@ConditionalOnProperty(prefix = "infinite.mybatis.sql", name = "enabled", havingValue = "true")
public class DatabaseInitConfig implements ApplicationListener<ApplicationReadyEvent> {

    private final DataSource dataSource;
    private final DatabaseInitializerProperties properties;

    /** 创建 SQL 脚本执行器 */
    @Bean
    public SqlScriptExecutor sqlScriptExecutor() {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        return new SqlScriptExecutor(jdbcTemplate, properties);
    }

    /** 应用启动完成后执行 SQL 脚本 使用 ApplicationReadyEvent 确保在所有 Bean 初始化完成后执行 */
    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        log.info("=".repeat(80));
        log.info("Starting SQL script initialization...");
        log.info("=".repeat(80));

        SqlScriptExecutor executor = sqlScriptExecutor();

        try {
            // 1. 初始化历史记录表
            executor.initHistoryTable();

            // 2. 加载所有 SQL 脚本
            List<Resource> schemaScripts = loadScripts(properties.getSchemaLocations());
            List<Resource> dataScripts = loadScripts(properties.getDataLocations());

            log.info(
                    "Found {} schema script(s) and {} data script(s)",
                    schemaScripts.size(),
                    dataScripts.size());

            // 3. 执行 Schema 脚本（DDL）
            int schemaExecuted = 0;
            int schemaSkipped = 0;
            for (Resource script : schemaScripts) {
                if (executor.executeScript(script, "SCHEMA")) {
                    schemaExecuted++;
                } else {
                    schemaSkipped++;
                }
            }

            // 4. 执行 Data 脚本（DML）
            int dataExecuted = 0;
            int dataSkipped = 0;
            for (Resource script : dataScripts) {
                if (executor.executeScript(script, "DATA")) {
                    dataExecuted++;
                } else {
                    dataSkipped++;
                }
            }

            // 5. 输出执行摘要
            log.info("=".repeat(80));
            log.info("SQL script initialization completed!");
            log.info("Schema scripts: {} executed, {} skipped", schemaExecuted, schemaSkipped);
            log.info("Data scripts: {} executed, {} skipped", dataExecuted, dataSkipped);
            log.info(
                    "Total: {} executed, {} skipped",
                    schemaExecuted + dataExecuted,
                    schemaSkipped + dataSkipped);
            log.info("=".repeat(80));

        } catch (Exception e) {
            log.error("=".repeat(80));
            log.error("SQL script initialization failed!", e);
            log.error("=".repeat(80));

            if (!properties.isContinueOnError()) {
                throw new RuntimeException("Failed to initialize database with SQL scripts", e);
            }
        }
    }

    /**
     * 加载 SQL 脚本资源
     *
     * @param patterns 路径模式数组
     * @return SQL 脚本资源列表
     */
    private List<Resource> loadScripts(String[] patterns) {
        List<Resource> resources = new ArrayList<>();
        ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

        for (String pattern : patterns) {
            try {
                Resource[] foundResources = resolver.getResources(pattern);
                List<Resource> sortedResources = Arrays.asList(foundResources);

                // 按文件名排序，确保执行顺序可预测
                sortedResources.sort(
                        Comparator.comparing(
                                r -> {
                                    try {
                                        return r.getFilename() != null ? r.getFilename() : "";
                                    } catch (Exception e) {
                                        return "";
                                    }
                                }));

                resources.addAll(sortedResources);

                log.debug("Pattern [{}] matched {} file(s)", pattern, foundResources.length);

            } catch (Exception e) {
                log.warn("Failed to load resources for pattern: {}", pattern, e);
                if (!properties.isContinueOnError()) {
                    throw new RuntimeException(
                            "Failed to load resources for pattern: " + pattern, e);
                }
            }
        }

        return resources;
    }
}
