package com.example.ex1.config;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.Base64;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class OpenTelemetryConfig {

    private final OtelBatchProcessorProperties batchProperties;

    @Value("${spring.application.name:rikkeipay-assistant}")
    private String applicationName;

    @Value("${management.otlp.tracing.endpoint:http://localhost:3000/api/public/otel/v1/traces}")
    private String otlpEndpoint;

    @Value("${langfuse.public-key:pk-lf-local}")
    private String langfusePublicKey;

    @Value("${langfuse.secret-key:sk-lf-local-secret}")
    private String langfuseSecretKey;

    @Value("${management.otlp.tracing.headers.Authorization:}")
    private String explicitAuthHeader;

    @PostConstruct
    public void logTracingInfrastructureConfig() {
        log.info("================================================================================");
        log.info(" [DISTRIBUTED TRACING INFRASTRUCTURE] - Langfuse & OpenTelemetry Initialized");
        log.info("================================================================================");
        log.info(" > Service Name             : {}", applicationName);
        log.info(" > OTLP Endpoint Target     : {}", otlpEndpoint);
        log.info(" > Authorization Header     : {}", getMaskedAuthHeader());
        log.info(" > Batch Span Processor Config (Congestion Defense Mode):");
        log.info("    * Max Queue Size (RAM)   : {} spans (Drop Spans on overflow to protect JVM)", batchProperties.getMaxQueueSize());
        log.info("    * Schedule Delay (Batch) : {} ms", batchProperties.getScheduleDelay().toMillis());
        log.info("    * Max Export Batch Size  : {} spans / batch", batchProperties.getMaxExportBatchSize());
        log.info("    * Export Timeout         : {} ms", batchProperties.getExportTimeout().toMillis());
        log.info(" > Non-Blocking Guarantee   : Banking transaction threads will NEVER block on OTLP network");
        log.info("================================================================================");
    }

    private String getMaskedAuthHeader() {
        String auth = getResolvedAuthHeader();
        if (auth.length() > 20) {
            return auth.substring(0, 15) + "..." + auth.substring(auth.length() - 5);
        }
        return "Basic ***";
    }

    private String getResolvedAuthHeader() {
        if (explicitAuthHeader != null && !explicitAuthHeader.isBlank()) {
            return explicitAuthHeader;
        }
        String credentials = langfusePublicKey + ":" + langfuseSecretKey;
        return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes());
    }

    @Bean
    @Primary
    public SpanExporter otlpHttpSpanExporter() {
        log.info("Initializing OTLP HTTP Span Exporter connecting to: {}", otlpEndpoint);
        return OtlpHttpSpanExporter.builder()
                .setEndpoint(otlpEndpoint)
                .setTimeout(batchProperties.getExportTimeout())
                .addHeader("Authorization", getResolvedAuthHeader())
                .build();
    }

    @Bean
    @Primary
    public BatchSpanProcessor batchSpanProcessor(SpanExporter spanExporter) {
        log.info("Configuring OpenTelemetry BatchSpanProcessor with safe bounded queue (maxQueueSize={}, scheduleDelay={}ms, maxBatchSize={})",
                batchProperties.getMaxQueueSize(),
                batchProperties.getScheduleDelay().toMillis(),
                batchProperties.getMaxExportBatchSize());

        return BatchSpanProcessor.builder(spanExporter)
                .setMaxQueueSize(batchProperties.getMaxQueueSize())
                .setScheduleDelay(batchProperties.getScheduleDelay())
                .setMaxExportBatchSize(batchProperties.getMaxExportBatchSize())
                .setExporterTimeout(batchProperties.getExportTimeout())
                .build();
    }

    @Bean
    @Primary
    public SdkTracerProvider sdkTracerProvider(BatchSpanProcessor batchSpanProcessor) {
        Resource resource = Resource.getDefault().merge(
                Resource.create(
                        Attributes.of(
                                AttributeKey.stringKey("service.name"), applicationName,
                                AttributeKey.stringKey("service.version"), "1.0.0",
                                AttributeKey.stringKey("deployment.environment"), "production",
                                AttributeKey.stringKey("system.subsystem"), "payment-assistant-core"
                        )
                )
        );

        return SdkTracerProvider.builder()
                .addSpanProcessor(batchSpanProcessor)
                .setResource(resource)
                .build();
    }

    @Bean
    @Primary
    public OpenTelemetry openTelemetry(SdkTracerProvider sdkTracerProvider) {
        return OpenTelemetrySdk.builder()
                .setTracerProvider(sdkTracerProvider)
                .build();
    }

    @Bean
    @Primary
    public Tracer openTelemetryTracer(OpenTelemetry openTelemetry) {
        return openTelemetry.getTracer(applicationName, "1.0.0");
    }
}
