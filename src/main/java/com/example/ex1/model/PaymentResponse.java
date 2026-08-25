package com.example.ex1.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    private String transactionId;
    private String status; // SUCCESS, FAILED, PROCESSING
    private BigDecimal amount;
    private String currency;
    private String senderAccountId;
    private String receiverAccountId;
    private String traceId;
    private String spanId;
    private Instant timestamp;
    private String message;
}
