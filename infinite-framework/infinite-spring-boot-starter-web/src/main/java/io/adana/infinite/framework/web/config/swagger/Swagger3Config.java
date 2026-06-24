package io.adana.infinite.framework.web.config.swagger;

import static io.adana.infinite.framework.web.utils.WebFrameworkUtil.HEADER_TENANT_ID;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springdoc.core.customizers.OpenApiBuilderCustomizer;
import org.springdoc.core.customizers.ServerBaseUrlCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.core.providers.JavadocProvider;
import org.springdoc.core.service.OpenAPIService;
import org.springdoc.core.service.SecurityService;
import org.springdoc.core.utils.PropertyResolverUtils;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;

/**
 * @author sakura
 * @version 1.0
 * @description
 *     <p>swagger 接口文档配置类 &lt;pre&gt;@EnableOpenApi&lt;/pre&gt; enable open api doc 3.0.0
 * @date 2020/10/23 14:58
 */
@AutoConfiguration
@ConditionalOnClass({OpenAPI.class})
@EnableConfigurationProperties(SwaggerProperties.class)
@ConditionalOnProperty(
        prefix = "springdoc.api-docs",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true)
public class Swagger3Config {

    public static GroupedOpenApi buildGroupedOpenApi(String group) {
        return buildGroupedOpenApi(group, group);
    }

    public static GroupedOpenApi buildGroupedOpenApi(String group, String path) {
        return GroupedOpenApi.builder()
                .group(group)
                .pathsToMatch("/admin-api/" + path + "/**", "/app-api/" + path + "/**")
                .addOperationCustomizer(
                        (operation, handlerMethod) ->
                                operation
                                        .addParametersItem(buildTenantHeaderParameter())
                                        .addParametersItem(buildSecurityHeaderParameter()))
                .build();
    }

    /**
     * 构建 Tenant 租户编号请求头参数
     *
     * @return 多租户参数
     */
    private static Parameter buildTenantHeaderParameter() {
        return new Parameter()
                // header 名
                .name(HEADER_TENANT_ID)
                .description("租户编号")
                // 请求 header
                .in(String.valueOf(SecurityScheme.In.HEADER))
                // 默认：使用租户编号为 1
                .schema(
                        new IntegerSchema()
                                ._default(1L)
                                .name(HEADER_TENANT_ID)
                                .description("租户编号"));
    }

    /**
     * 构建 Authorization 认证请求头参数
     *
     * <p>解决 Knife4j <a href="https://gitee.com/xiaoym/knife4j/issues/I69QBU">Authorize
     * 未生效，请求header里未包含参数</a>
     *
     * @return 认证参数
     */
    private static Parameter buildSecurityHeaderParameter() {
        return new Parameter()
                .name(HttpHeaders.AUTHORIZATION)
                .description("认证 Token")
                .in(String.valueOf(SecurityScheme.In.HEADER))
                .schema(
                        new StringSchema()
                                ._default("Bearer test1")
                                .name(HEADER_TENANT_ID)
                                .description("认证 Token"));
    }

    // ========== 分组 OpenAPI 配置 ==========

    /**
     * @return Docket
     * @description
     *     <p>the function generated some api from the annotation of method.
     */
    @Bean
    public OpenAPI createApi(SwaggerProperties properties) {
        Map<String, SecurityScheme> securitySchemas = buildSecuritySchemes();
        OpenAPI openAPI =
                new OpenAPI()
                        // 接口信息
                        .info(buildInfo(properties))
                        // 接口安全配置
                        .components(new Components().securitySchemes(securitySchemas))
                        .addSecurityItem(
                                new SecurityRequirement().addList(HttpHeaders.AUTHORIZATION));
        securitySchemas
                .keySet()
                .forEach(key -> openAPI.addSecurityItem(new SecurityRequirement().addList(key)));
        return openAPI;
    }

    private Map<String, SecurityScheme> buildSecuritySchemes() {
        Map<String, SecurityScheme> securitySchemes = new HashMap<>();
        SecurityScheme securityScheme =
                new SecurityScheme()
                        // 类型
                        .type(SecurityScheme.Type.APIKEY)
                        // 请求头的 name
                        .name(HttpHeaders.AUTHORIZATION)
                        // token 所在位置
                        .in(SecurityScheme.In.HEADER);
        securitySchemes.put(HttpHeaders.AUTHORIZATION, securityScheme);
        return securitySchemes;
    }

    /**
     * @return Info
     * @description
     *     <p>this describes some information about api, title, connection,version and etc.
     */
    private Info buildInfo(SwaggerProperties properties) {
        return new Info()
                .title(properties.getTitle())
                .description(properties.getDescription())
                .version(properties.getVersion())
                .contact(
                        new Contact()
                                .name(properties.getAuthor())
                                .url(properties.getUrl())
                                .email(properties.getEmail()))
                .license(
                        new License()
                                .name(properties.getLicense())
                                .url(properties.getLicenseUrl()));
    }

    /** 自定义 OpenAPI 处理器 */
    @Bean
    @Primary // 目的：以我们创建的 OpenAPIService Bean 为主，避免一键改包后，启动报错！
    public OpenAPIService openApiBuilder(
            Optional<OpenAPI> openAPI,
            SecurityService securityParser,
            SpringDocConfigProperties springDocConfigProperties,
            PropertyResolverUtils propertyResolverUtils,
            Optional<List<OpenApiBuilderCustomizer>> openApiBuilderCustomizers,
            Optional<List<ServerBaseUrlCustomizer>> serverBaseUrlCustomizers,
            Optional<JavadocProvider> javadocProvider) {

        return new OpenAPIService(
                openAPI,
                securityParser,
                springDocConfigProperties,
                propertyResolverUtils,
                openApiBuilderCustomizers,
                serverBaseUrlCustomizers,
                javadocProvider);
    }

    /** 所有模块的 API 分组 */
    @Bean
    public GroupedOpenApi allGroupedOpenApi() {
        return buildGroupedOpenApi("all", "");
    }
}
