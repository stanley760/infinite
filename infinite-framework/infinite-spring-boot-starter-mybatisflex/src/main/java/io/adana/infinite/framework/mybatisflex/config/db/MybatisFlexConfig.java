package io.adana.infinite.framework.mybatisflex.config.db;

import com.mybatisflex.core.FlexGlobalConfig;
import com.mybatisflex.core.keygen.KeyGeneratorFactory;
import com.mybatisflex.spring.boot.MyBatisFlexCustomizer;
import io.adana.infinite.framework.id.LeafIdConfiguration;
import io.adana.infinite.framework.id.api.DistributedIdApi;
import io.adana.infinite.framework.mybatisflex.listener.FieldFillOnInsertListener;
import io.adana.infinite.framework.mybatisflex.listener.FieldFillOnUpdateListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * @author stanley
 * MyBatis-Flex 配置类
 *
 * @date 2024-03-25 11:33
 * @version 1.0
 */
@Slf4j
@AutoConfiguration(after = LeafIdConfiguration.class)
@RequiredArgsConstructor
@EnableTransactionManagement
@MapperScan({"io.adana.infinite.**.mapper", "io.adana.infinite.**.dao"})
@ConditionalOnClass(name = "com.mybatisflex.core.FlexGlobalConfig")
public class MybatisFlexConfig implements MyBatisFlexCustomizer {

    private final DistributedIdApi distributedIdApi;

    /**
     * 显式地声明 DefinedIdGenerator 为 Spring Bean
     *
     * @return DefinedIdGenerator 实例
     */
    @Bean
    public DefinedIdGenerator definedIdGenerator() {
        return new DefinedIdGenerator(distributedIdApi);
    }


    @Bean
    public FieldFillOnInsertListener fieldFillOnInsertListener() {
        return new FieldFillOnInsertListener();
    }

    @Bean
    public FieldFillOnUpdateListener fieldFillOnUpdateListener() {
        return new FieldFillOnUpdateListener();
    }

    /**
     * 自定义 MyBatis-Flex 全局配置 在这里注册自定义的 ID 生成器
     *
     * @param globalConfig MyBatis-Flex 全局配置对象
     */
    @Override
    public void customize(FlexGlobalConfig globalConfig) {
        // 注册自定义的 ID 生成器到 MyBatis-Flex 的 KeyGeneratorFactory
        // 使用 "definedId" 作为生成器的名称，可以在 @Id 注解中通过 value 属性引用
        KeyGeneratorFactory.register("definedId", definedIdGenerator());

        log.info("MyBatis-Flex custom ID generator 'definedId' registered successfully");
    }
}
