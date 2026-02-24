package io.adana.infinite.framework.mybatis.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author ywb
 * @description: 数据库初始化配置属性
 * @datetime 2024-03-25 14:00
 * @version: 1.0
 */
@Data
@ConfigurationProperties(prefix = "infinite.mybatis.sql")
public class DatabaseInitializerProperties {

    /**
     * 是否启用 SQL 脚本自动执行
     * 默认为 false，需要显式开启
     */
    private boolean enabled = false;

    /**
     * 执行 SQL 脚本时遇到错误是否继续执行
     * 默认为 false，遇到错误会停止执行
     */
    private boolean continueOnError = false;

    /**
     * SQL 文件编码
     * 默认为 UTF-8
     */
    private String encoding = "UTF-8";

    /**
     * SQL 语句分隔符
     * 默认为分号
     */
    private String separator = ";";

    /**
     * 是否允许重新执行已修改的脚本
     * 默认为 false，如果脚本内容发生变化会报错
     * 设置为 true 则会重新执行修改后的脚本
     */
    private boolean allowModified = false;

    /**
     * Schema 脚本位置（DDL 脚本）
     * 支持 Ant 风格的路径模式
     * classpath*: 表示扫描所有 jar 包和类路径
     */
    private String[] schemaLocations = {
        "classpath*:db/schema/**/*.sql"
    };

    /**
     * Data 脚本位置（DML 脚本）
     * 支持 Ant 风格的路径模式
     */
    private String[] dataLocations = {
        "classpath*:db/data/**/*.sql"
    };
}
