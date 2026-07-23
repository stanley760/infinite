package io.adana.infinite.framework.data.permission.config;

import com.mybatisflex.core.dialect.DbType;
import com.mybatisflex.core.dialect.DialectFactory;
import io.adana.infinite.framework.data.permission.aop.DataPermissionAnnotationAdvisor;
import io.adana.infinite.framework.data.permission.dialect.DataPermissionDialect;
import io.adana.infinite.framework.data.permission.rpc.DataPermissionRequestInterceptor;
import io.adana.infinite.framework.data.permission.rpc.DataPermissionRpcWebFilter;
import io.adana.infinite.framework.data.permission.rule.DataPermissionRule;
import io.adana.infinite.framework.data.permission.rule.DataPermissionRuleFactory;
import io.adana.infinite.framework.data.permission.rule.DataPermissionRuleFactoryImpl;
import java.util.List;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.event.EventListener;

/**
 * 数据权限的自动配置类
 *
 * <p>核心配置：
 *
 * <ol>
 *   <li>注册 {@link DataPermissionRuleFactory}，管理所有数据权限规则
 *   <li>注册 {@link DataPermissionDialect}，通过 MyBatis-Flex 的 prepareAuth 机制注入权限条件
 *   <li>注册 {@link DataPermissionAnnotationAdvisor}，AOP 拦截 @DataPermission 注解
 *   <li>注册 RPC 传播组件（Feign 拦截器 + Web Filter）
 * </ol>
 *
 * @author stanley
 */
@AutoConfiguration
@Slf4j
public class DataPermissionAutoConfiguration {

    @Bean
    public DataPermissionRuleFactory dataPermissionRuleFactory(List<DataPermissionRule> rules) {
        return new DataPermissionRuleFactoryImpl(rules);
    }

    @Bean
    @ConditionalOnBean(DataPermissionRuleFactory.class)
    public DataPermissionDialect dataPermissionDialect(DataPermissionRuleFactory ruleFactory) {
        return new DataPermissionDialect(ruleFactory);
    }

    /**
     * 应用启动后，将 DataPermissionDialect 注册到 DialectFactory
     *
     * <p>需要在 ApplicationReadyEvent 之后执行，因为此时 DataSource 已初始化，可以确定数据库类型。
     */
    @Bean
    public DataPermissionDialectRegister dataPermissionDialectRegister(
            DataSource dataSource, DataPermissionDialect dialect) {
        return new DataPermissionDialectRegister(dataSource, dialect);
    }

    @Bean
    public DataPermissionAnnotationAdvisor dataPermissionAnnotationAdvisor() {
        return new DataPermissionAnnotationAdvisor();
    }

    // ========== RPC 传播 ==========

    @Bean
    @ConditionalOnClass(name = "feign.RequestInterceptor")
    @ConditionalOnProperty(
            prefix = "infinite.data-permission.rpc",
            name = "enable",
            havingValue = "true",
            matchIfMissing = true)
    public DataPermissionRequestInterceptor dataPermissionRequestInterceptor() {
        return new DataPermissionRequestInterceptor();
    }

    @Bean
    @ConditionalOnProperty(
            prefix = "infinite.data-permission.rpc",
            name = "enable",
            havingValue = "true",
            matchIfMissing = true)
    public DataPermissionRpcWebFilter dataPermissionRpcWebFilter() {
        return new DataPermissionRpcWebFilter();
    }

    /** 方言注册器，在应用启动后自动注册 DataPermissionDialect */
    @Slf4j
    public static class DataPermissionDialectRegister {

        private final DataSource dataSource;
        private final DataPermissionDialect dialect;

        public DataPermissionDialectRegister(DataSource dataSource, DataPermissionDialect dialect) {
            this.dataSource = dataSource;
            this.dialect = dialect;
        }

        @EventListener(ApplicationReadyEvent.class)
        public void onApplicationReady() {
            try {
                // 从 DataSource 获取数据库类型
                String databaseProductName =
                        dataSource.getConnection().getMetaData().getDatabaseProductName();
                DbType dbType = resolveDbType(databaseProductName);
                if (dbType != null) {
                    DialectFactory.registerDialect(dbType, dialect);
                    log.info("[DataPermissionDialectRegister][注册数据权限方言成功，dbType={}]", dbType);
                } else {
                    log.warn(
                            "[DataPermissionDialectRegister][无法识别数据库类型: {}，使用 MYSQL 作为默认]",
                            databaseProductName);
                    DialectFactory.registerDialect(DbType.MYSQL, dialect);
                }
            } catch (Exception e) {
                log.error("[DataPermissionDialectRegister][注册数据权限方言失败]", e);
            }
        }

        private DbType resolveDbType(String productName) {
            if (productName == null) {
                return null;
            }
            String upper = productName.toUpperCase();
            if (upper.contains("MYSQL")) {
                return DbType.MYSQL;
            }
            if (upper.contains("POSTGRE")) {
                return DbType.POSTGRE_SQL;
            }
            if (upper.contains("ORACLE")) {
                return DbType.ORACLE;
            }
            if (upper.contains("MARIADB")) {
                return DbType.MARIADB;
            }
            if (upper.contains("H2")) {
                return DbType.H2;
            }
            if (upper.contains("DM")) {
                return DbType.DM;
            }
            if (upper.contains("SQL SERVER") || upper.contains("SQLSERVER")) {
                return DbType.SQLSERVER;
            }
            return null;
        }
    }
}
