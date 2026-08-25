package com.example.ex1;

import com.example.ex1.config.OtelBatchProcessorProperties;
import com.example.ex1.model.PaymentRequest;
import com.example.ex1.model.PaymentResponse;
import com.example.ex1.service.PaymentService;
import io.opentelemetry.api.trace.Tracer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class Ex1ApplicationTests {

    @Autowired
    private OtelBatchProcessorProperties batchProperties;

    @Autowired
    private Tracer tracer;

    @Autowired
    private PaymentService paymentService;

    @Test
    @DisplayName("Kiểm tra nạp đúng các tham số Batch Processor an toàn từ application.yml")
    void testBatchProcessorPropertiesLoaded() {
        assertNotNull(batchProperties, "BatchProperties phải được khởi tạo");
        assertEquals(2048, batchProperties.getMaxQueueSize(), "max-queue-size phải là 2048");
        assertEquals(5000, batchProperties.getScheduleDelay().toMillis(), "schedule-delay phải là 5000ms");
        assertEquals(512, batchProperties.getMaxExportBatchSize(), "max-export-batch-size phải là 512");
        assertEquals(30000, batchProperties.getExportTimeout().toMillis(), "export-timeout phải là 30000ms");
    }

    @Test
    @DisplayName("Kiểm tra OpenTelemetry Tracer bean hoạt động")
    void testTracerBeanInjected() {
        assertNotNull(tracer, "OpenTelemetry Tracer phải được tiêm thành công");
    }

    @Test
    @DisplayName("Kiểm tra luồng chuyển tiền RikkeiPay sinh TraceId và SpanId thành công")
    void testPaymentTransferTracing() {
        PaymentRequest request = PaymentRequest.builder()
                .senderAccountId("ACC-1001")
                .receiverAccountId("ACC-2002")
                .amount(new BigDecimal("1500000"))
                .currency("VND")
                .customerId("CUST-TEST-999")
                .message("Unit Test RikkeiPay Tracing")
                .build();

        PaymentResponse response = paymentService.processTransfer(request);

        assertNotNull(response);
        assertEquals("SUCCESS", response.getStatus());
        assertNotNull(response.getTraceId(), "TraceId không được rỗng");
        assertNotNull(response.getSpanId(), "SpanId không được rỗng");
        assertTrue(response.getTraceId().matches("^[0-9a-fA-F]{32}$"), "TraceId phải là chuỗi hex 32 ký tự hợp lệ");
    }
}

