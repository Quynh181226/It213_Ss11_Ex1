package com.example.ex1.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Data
@Component
@ConfigurationProperties(prefix = "management.tracing.otel.batch-processor")
public class OtelBatchProcessorProperties {

    /**
     * Kích thước hàng đợi tối đa trong bộ nhớ RAM.
     * Khi đầy, các span mới sẽ bị Drop để chống nghẽn và ngăn chặn OutOfMemoryError (OOM).
     */
    private int maxQueueSize = 2048;

    /**
     * Khoảng trễ tối đa (delay) trước khi gom lô gửi đi Langfuse Server.
     */
    private Duration scheduleDelay = Duration.ofMillis(5000);

    /**
     * Số lượng trace span tối đa gửi trong một batch HTTP request.
     */
    private int maxExportBatchSize = 512;

    /**
     * Thời gian timeout tối đa cho mỗi đợt export span qua mạng OTLP HTTP.
     */
    private Duration exportTimeout = Duration.ofMillis(30000);
}
