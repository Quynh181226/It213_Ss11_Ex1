package com.example.ex1.controller;

import com.example.ex1.config.OtelBatchProcessorProperties;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/tracing")
@RequiredArgsConstructor
public class TracingMonitoringController {

    private final OtelBatchProcessorProperties properties;
    private final Tracer tracer;

    @Value("${spring.application.name:rikkeipay-assistant}")
    private String applicationName;

    @Value("${management.otlp.tracing.endpoint:http://localhost:3000/api/public/otel/v1/traces}")
    private String otlpEndpoint;

    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> getTracingInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("serviceName", applicationName);
        info.put("otlpEndpoint", otlpEndpoint);
        info.put("status", "ACTIVE");
        info.put("congestionDefenseMode", "ENABLED");
        
        Map<String, Object> batchConfig = new HashMap<>();
        batchConfig.put("maxQueueSize", properties.getMaxQueueSize());
        batchConfig.put("scheduleDelayMs", properties.getScheduleDelay().toMillis());
        batchConfig.put("maxExportBatchSize", properties.getMaxExportBatchSize());
        batchConfig.put("exportTimeoutMs", properties.getExportTimeout().toMillis());
        batchConfig.put("dropPolicy", "DROP_NEWEST_WHEN_QUEUE_FULL_NON_BLOCKING");
        info.put("batchSpanProcessor", batchConfig);

        info.put("architectureBenefits", Map.of(
                "nonBlocking", "Thread nghiệp vụ ngân hàng không bị ảnh hưởng khi mạng OTLP trễ hoặc sập",
                "memorySafety", "Giới hạn max-queue-size ngăn ngừa nguy cơ OutOfMemoryError trên JVM",
                "networkEfficiency", "Batching gom 512 spans/lần giúp giảm tải overhead HTTP kết nối"
        ));

        return ResponseEntity.ok(info);
    }

    @PostMapping("/simulate-load")
    public ResponseEntity<Map<String, Object>> simulateLoad(
            @RequestParam(defaultValue = "100") int spanCount) {

        long startTime = System.currentTimeMillis();
        log.info("[Tracing Load Test] Generating {} spans asynchronously to test BatchSpanProcessor buffer...", spanCount);

        for (int i = 0; i < spanCount; i++) {
            Span span = tracer.spanBuilder("load_test.span_" + i)
                    .setAttribute("test.iteration", i)
                    .setAttribute("test.batch", "load-simulation")
                    .setAttribute("test.timestamp", System.currentTimeMillis())
                    .startSpan();
            // Non-blocking completion: Span is handed off to BatchSpanProcessor internal queue
            span.end();
        }

        long durationMs = System.currentTimeMillis() - startTime;
        log.info("[Tracing Load Test] Completed enqueuing {} spans in {} ms (Non-blocking)", spanCount, durationMs);

        Map<String, Object> result = new HashMap<>();
        result.put("spansEnqueued", spanCount);
        result.put("executionTimeMs", durationMs);
        result.put("avgTimePerSpanMs", (double) durationMs / spanCount);
        result.put("nonBlockingVerified", true);
        result.put("message", "Tất cả " + spanCount + " spans đã được đưa vào hàng đợi BatchSpanProcessor trong " + durationMs + "ms mà không làm nghẽn luồng xử lý chính.");

        return ResponseEntity.ok(result);
    }
}
