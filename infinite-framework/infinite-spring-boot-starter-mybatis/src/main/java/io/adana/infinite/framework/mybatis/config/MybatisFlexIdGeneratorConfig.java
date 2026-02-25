package io.adana.infinite.framework.mybatis.config;

import com.mybatisflex.core.FlexGlobalConfig;
import com.mybatisflex.core.keygen.KeyGeneratorFactory;
import com.mybatisflex.spring.boot.MyBatisFlexCustomizer;
import io.adana.infinite.framework.id.api.DistributedIdApi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author ywb
 * @description: MyBatis-Flex ID 生成器配置类
 * 该配置类负责将 infinite-spring-boot-starter-id 模块的分布式 ID 生成器注册到 MyBatis-Flex 中
 * 使得在实体类中使用 @Id(keyType = KeyType.Generator, value = "definedId") 时能够自动生成分布式 ID
 *
 * 使用示例：
 * <pre>
 * {@code
 * @Table("user")
 * public class User {
 *     @Id(keyType = KeyType.Generator, value = "definedId")
 *     private Long id;
 *     // other fields...
 * }
 * }
 * </pre>
 *
 * @datetime 2024-03-25 11:33
 * @version: 1.0
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@ConditionalOnClass(name = "com.mybatisflex.core.FlexGlobalConfig")
public class MybatisFlexIdGeneratorConfig implements MyBatisFlexCustomizer {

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

    /**
     * 自定义 MyBatis-Flex 全局配置
     * 在这里注册自定义的 ID 生成器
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
