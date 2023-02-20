package io.adana.infinite.common.web.config;

import io.adana.infinite.common.dependencies.domain.consts.CommonConstant;
import io.adana.infinite.common.dependencies.domain.consts.HeaderConstant;
import io.swagger.annotations.ApiOperation;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import springfox.documentation.builders.ApiInfoBuilder;
import springfox.documentation.builders.PathSelectors;
import springfox.documentation.builders.RequestHandlerSelectors;
import springfox.documentation.service.*;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spi.service.contexts.SecurityContext;
import springfox.documentation.spring.web.plugins.Docket;
import springfox.documentation.swagger2.annotations.EnableSwagger2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author sakura
 * @version 1.0
 * @description <p>
 * swagger 接口文档配置类
 * &lt;pre&gt;@EnableOpenApi&lt;/pre&gt; enable open api doc 3.0.0
 * </p>
 * @date 2020/10/23 14:58
 */
@Configuration
@EnableSwagger2
public class Swagger3Config {

    /**
     * @return Docket
     * @description <p>
     * the function generated some api from the annotation of method.
     * </p>
     */
    @Bean
    public Docket createRestApi() {
        return new Docket(DocumentationType.SWAGGER_2)
                .apiInfo(apiInfo())
                .select()
                .apis(RequestHandlerSelectors.withMethodAnnotation(ApiOperation.class))
                .paths(PathSelectors.any())
                .build()
                // add the function of logon authentication
                .securitySchemes(securitySchemes())
                .securityContexts(securityContexts());
    }

    /**
     * @return ApiInfo
     * @description <p>
     * this describes some information about api,
     * title, connection,version and etc.
     * </p>
     */
    private ApiInfo apiInfo() {
        return new ApiInfoBuilder()
                .title("# Infinite—knife4j restful 接口文档")
                .description("注意当前接口仅提供给开发测试环境,产线环境应禁用该访问路径")
                .contact(new Contact("Sakura", "https://github.com/sakurasis/infinite.git", "merin@outlook.com"))
                .version("1.1.0")
                .build();
    }

    private List<SecurityScheme> securitySchemes() {
        //configure the information of request header.
        List<SecurityScheme> schemes = new ArrayList<>();
        ApiKey apiKey = new ApiKey(CommonConstant.TOKEN_TYPE, HeaderConstant.TOKEN_HEADER, "header");
        schemes.add(apiKey);
        return schemes;
    }

    private List<SecurityContext> securityContexts() {
        SecurityContext context = SecurityContext.builder()
                .securityReferences(getDefaultAuth())
                .build();
        return Collections.singletonList(context);
    }

    private List<SecurityReference> getDefaultAuth() {
        List<SecurityReference> result = new ArrayList<>();
        AuthorizationScope authorizationScope = new AuthorizationScope("global", "accessEverything");
        AuthorizationScope[] authorizationScopes = new AuthorizationScope[1];
        authorizationScopes[0] = authorizationScope;
        result.add(new SecurityReference("JWT", authorizationScopes));
        return result;
    }
}
