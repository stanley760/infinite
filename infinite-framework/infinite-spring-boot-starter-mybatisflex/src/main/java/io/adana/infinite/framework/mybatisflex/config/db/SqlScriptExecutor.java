package io.adana.infinite.framework.mybatisflex.config.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.adana.infinite.framework.mybatisflex.domain.DatabaseInitializerProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.DigestUtils;

/**
 * SQL 脚本执行器 负责执行 SQL 脚本并记录执行历史，确保脚本只执行一次
 *
 * @author stanley
 * @date 2024-03-25 15:00
 * @version 1.0
 */
@Slf4j
@RequiredArgsConstructor
public class SqlScriptExecutor {

    private final JdbcTemplate jdbcTemplate;
    private final DatabaseInitializerProperties properties;

    /** 脚本历史记录表名 */
    private static final String HISTORY_TABLE = "infinite_sql_script_history";

    /** 本次启动会话中已执行的脚本名集合 用于避免同一次启动中重复执行同一脚本 */
    private final Set<String> executedScriptsInSession = ConcurrentHashMap.newKeySet();

    /** 历史表是否已初始化的标记 */
    private volatile boolean historyTableInitialized = false;

    /** 初始化历史记录表 使用双重检查锁定确保只创建一次 */
    public void initHistoryTable() {
        if (historyTableInitialized) {
            log.debug("History table already initialized in this session");
            return;
        }

        synchronized (this) {
            if (historyTableInitialized) {
                return;
            }

            String createTableSql =
                    """
                CREATE TABLE IF NOT EXISTS `%s` (
                    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
                    `script_name` VARCHAR(255) NOT NULL COMMENT '脚本文件名',
                    `script_path` VARCHAR(500) NOT NULL COMMENT '脚本路径',
                    `script_type` VARCHAR(20) NOT NULL COMMENT '脚本类型：SCHEMA/DATA',
                    `checksum` VARCHAR(64) NOT NULL COMMENT '脚本内容校验和(MD5)',
                    `executed_time` DATETIME NOT NULL COMMENT '执行时间',
                    `execution_time_ms` BIGINT NOT NULL COMMENT '执行耗时(毫秒)',
                    `success` TINYINT(1) NOT NULL COMMENT '是否成功：0-失败，1-成功',
                    `error_message` TEXT COMMENT '错误信息',
                    UNIQUE KEY `uk_script_name` (`script_name`),
                    KEY `idx_script_type` (`script_type`),
                    KEY `idx_executed_time` (`executed_time`)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SQL脚本执行历史记录表'
                """
                            .formatted(HISTORY_TABLE);

            try {
                jdbcTemplate.execute(createTableSql);
                historyTableInitialized = true;
                log.info("SQL script history table [{}] initialized", HISTORY_TABLE);
            } catch (Exception e) {
                log.error("Failed to create history table", e);
                throw new RuntimeException("Failed to create history table", e);
            }
        }
    }

    /**
     * 检查脚本是否已执行 首先检查本次会话内存缓存，然后检查数据库历史记录
     *
     * @param scriptName 脚本名称
     * @return true-已执行，false-未执行
     */
    public boolean isScriptExecuted(String scriptName) {
        // 1. 首先检查本次会话是否已执行（内存检查，无需访问数据库）
        if (executedScriptsInSession.contains(scriptName)) {
            log.debug("Script [{}] already executed in current session", scriptName);
            return true;
        }

        // 2. 检查历史表是否存在（避免在表未初始化时查询）
        if (!historyTableExists()) {
            log.debug(
                    "History table not exists yet, script [{}] considered as not executed",
                    scriptName);
            return false;
        }

        // 3. 检查数据库历史记录
        String sql =
                "SELECT COUNT(*) FROM " + HISTORY_TABLE + " WHERE script_name = ? AND success = 1";
        try {
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, scriptName);
            boolean executed = count != null && count > 0;
            if (executed) {
                log.debug("Script [{}] found in database history", scriptName);
            }
            return executed;
        } catch (Exception e) {
            log.warn("Failed to check script execution status: {}", scriptName, e);
            return false;
        }
    }

    /**
     * 检查历史表是否存在
     *
     * @return true-表已存在，false-表不存在
     */
    private boolean historyTableExists() {
        if (historyTableInitialized) {
            return true;
        }
        try {
            // 使用 MySQL 的方式检查表是否存在
            String sql =
                    "SELECT 1 FROM information_schema.tables "
                            + "WHERE table_schema = DATABASE() AND table_name = ?";
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, HISTORY_TABLE);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 检查脚本内容是否发生变化
     *
     * @param scriptName 脚本名称
     * @param checksum 当前脚本的校验和
     * @return true-内容已变化，false-内容未变化
     */
    public boolean isScriptChanged(String scriptName, String checksum) {
        // 如果历史表不存在，认为没有变化（首次执行）
        if (!historyTableExists()) {
            return false;
        }

        String sql =
                "SELECT checksum FROM " + HISTORY_TABLE + " WHERE script_name = ? AND success = 1";
        try {
            String oldChecksum = jdbcTemplate.queryForObject(sql, String.class, scriptName);
            return !checksum.equals(oldChecksum);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 执行 SQL 脚本
     *
     * @param resource SQL 脚本资源
     * @param scriptType 脚本类型（SCHEMA/DATA）
     * @return true-执行成功，false-执行失败或已跳过
     */
    public boolean executeScript(Resource resource, String scriptType) {
        String scriptName = resource.getFilename();
        if (scriptName == null) {
            log.warn("Script filename is null, skipping");
            return false;
        }

        try {
            // 读取脚本内容
            String scriptContent = readScriptContent(resource);
            String checksum = calculateChecksum(scriptContent);

            // 检查是否已执行
            if (isScriptExecuted(scriptName)) {
                // 检查内容是否变化
                if (isScriptChanged(scriptName, checksum)) {
                    log.warn(
                            "Script [{}] has been modified since last execution! Checksum changed.",
                            scriptName);
                    if (!properties.isAllowModified()) {
                        log.error(
                                "Script modification is not allowed. Set 'allow-modified=true' to re-execute.");
                        return false;
                    }
                    log.info("Re-executing modified script: {}", scriptName);
                } else {
                    log.debug("Script [{}] already executed, skipping", scriptName);
                    return true;
                }
            }

            // 执行脚本
            log.info("Executing SQL script: {} (type: {})", scriptName, scriptType);
            long startTime = System.currentTimeMillis();

            try {
                executeSqlContent(scriptContent);
                long executionTime = System.currentTimeMillis() - startTime;

                // 记录执行成功
                recordExecution(
                        scriptName,
                        resource.getDescription(),
                        scriptType,
                        checksum,
                        executionTime,
                        true,
                        null);

                // 添加到本次会话已执行集合（避免重复执行）
                executedScriptsInSession.add(scriptName);

                log.info("Successfully executed script [{}] in {} ms", scriptName, executionTime);
                return true;

            } catch (Exception e) {
                long executionTime = System.currentTimeMillis() - startTime;
                String errorMessage = e.getMessage();

                // 记录执行失败
                recordExecution(
                        scriptName,
                        resource.getDescription(),
                        scriptType,
                        checksum,
                        executionTime,
                        false,
                        errorMessage);

                log.error("Failed to execute script [{}]: {}", scriptName, errorMessage);

                if (!properties.isContinueOnError()) {
                    throw e;
                }
                return false;
            }

        } catch (Exception e) {
            log.error("Error processing script: {}", scriptName, e);
            if (!properties.isContinueOnError()) {
                throw new RuntimeException("Failed to execute script: " + scriptName, e);
            }
            return false;
        }
    }

    /** 读取脚本内容 */
    private String readScriptContent(Resource resource) throws IOException {
        try (InputStream is = resource.getInputStream()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** 计算脚本内容的 MD5 校验和 */
    private String calculateChecksum(String content) {
        return DigestUtils.md5DigestAsHex(content.getBytes(StandardCharsets.UTF_8));
    }

    /** 执行 SQL 内容 */
    private void executeSqlContent(String sqlContent) {
        // 按分隔符分割 SQL 语句
        String[] statements = sqlContent.split(properties.getSeparator());

        for (String statement : statements) {
            String trimmed = statement.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("--") && !trimmed.startsWith("#")) {
                jdbcTemplate.execute(trimmed);
            }
        }
    }

    /** 记录脚本执行历史 */
    private void recordExecution(
            String scriptName,
            String scriptPath,
            String scriptType,
            String checksum,
            long executionTimeMs,
            boolean success,
            String errorMessage) {
        String sql =
                """
            INSERT INTO %s (script_name, script_path, script_type, checksum,
                           executed_time, execution_time_ms, success, error_message)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                script_path = VALUES(script_path),
                checksum = VALUES(checksum),
                executed_time = VALUES(executed_time),
                execution_time_ms = VALUES(execution_time_ms),
                success = VALUES(success),
                error_message = VALUES(error_message)
            """
                        .formatted(HISTORY_TABLE);

        try {
            jdbcTemplate.update(
                    sql,
                    scriptName,
                    scriptPath,
                    scriptType,
                    checksum,
                    Timestamp.valueOf(LocalDateTime.now()),
                    executionTimeMs,
                    success ? 1 : 0,
                    errorMessage);
        } catch (Exception e) {
            log.error("Failed to record script execution history", e);
        }
    }

    /** 获取已执行的脚本列表 */
    public List<String> getExecutedScripts() {
        String sql =
                "SELECT script_name FROM "
                        + HISTORY_TABLE
                        + " WHERE success = 1 ORDER BY executed_time";
        try {
            return jdbcTemplate.queryForList(sql, String.class);
        } catch (Exception e) {
            log.warn("Failed to get executed scripts list", e);
            return List.of();
        }
    }
}
