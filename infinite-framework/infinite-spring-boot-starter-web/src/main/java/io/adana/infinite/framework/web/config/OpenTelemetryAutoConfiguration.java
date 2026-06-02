package io.adana.infinite.framework.web.config;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.exporter.otlp.trace.OtlpGrpcSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenTelemetry 自动配置类
 * <p>
 * 当启用 OpenTelemetry 时，自动配置链路追踪功能
 * 适用于所有依赖 web starter 的应用（包括 admin、gateway、biz 服务等）
 * </p>
 *
 * @author stanley
 * @date 2026/06/02
 */
@Configuration
@ConditionalOnProperty(prefix = "opentelemetry", name = "enabled", havingValue = "true")
public class OpenTelemetryAutoConfiguration {

    @Value("${spring.application.name:unknown}")
    private String applicationName;

    @Value("${opentelemetry.endpoint:http://localhost:4317}")
    private String endpoint;

    @Bean
    public OpenTelemetry openTelemetry() {
        // 创建 OTLP gRPC Span Exporter
        OtlpGrpcSpanExporter spanExporter = OtlpGrpcSpanExporter.builder()
                .setEndpoint(endpoint)
                .build();

        // 创建 Resource，设置服务名称（直接使用字符串 key，避免依赖 semconv 包）
        Attributes attributes = Attributes.of(
                AttributeKey.stringKey("service.name"), applicationName
        );
        Resource resource = Resource.getDefault().merge(Resource.create(attributes));

        // 创建 Tracer Provider
        SdkTracerProvider tracerProvider = SdkTracerProvider.builder()
                .addSpanProcessor(SimpleSpanProcessor.create(spanExporter))
                .setResource(resource)
                .build();

        // 创建 OpenTelemetry 实例
        return OpenTelemetrySdk.builder()
                .setTracerProvider(tracerProvider)
                .build();
    }

    @Bean
    public Tracer tracer(OpenTelemetry openTelemetry) {
        return openTelemetry.getTracer(applicationName);
    }
}
