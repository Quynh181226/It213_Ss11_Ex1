package com.example.ex1.service;

import com.example.ex1.model.PaymentRequest;
import com.example.ex1.model.PaymentResponse;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final Tracer tracer;

    public PaymentResponse processTransfer(PaymentRequest request) {
        String transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("[RikkeiPay Transfer] Starting payment transaction {} from {} to {} with amount {} {}",
                transactionId, request.getSenderAccountId(), request.getReceiverAccountId(),
                request.getAmount(), request.getCurrency());

        // 1. Root Banking Span
        Span rootSpan = tracer.spanBuilder("rikkeipay.transfer")
                .setAttribute("payment.transaction_id", transactionId)
                .setAttribute("payment.sender_account", request.getSenderAccountId())
                .setAttribute("payment.receiver_account", request.getReceiverAccountId())
                .setAttribute("payment.amount", request.getAmount().doubleValue())
                .setAttribute("payment.currency", request.getCurrency() != null ? request.getCurrency() : "VND")
                .setAttribute("payment.customer_id", request.getCustomerId() != null ? request.getCustomerId() : "CUST-ANON")
                .startSpan();

        String traceId = rootSpan.getSpanContext().getTraceId();
        String spanId = rootSpan.getSpanContext().getSpanId();

        try (Scope scope = rootSpan.makeCurrent()) {
            // Child Span 1: Account Validation
            validateAccounts(request);

            // Child Span 2: Fraud Detection Check
            performFraudDetection(request, transactionId);

            // Child Span 3: Core Banking Ledger Transfer
            executeLedgerTransfer(request, transactionId);

            // Child Span 4: Notification Dispatch
            dispatchNotification(request, transactionId);

            rootSpan.setAttribute("payment.status", "SUCCESS");
            rootSpan.setStatus(StatusCode.OK);

            log.info("[RikkeiPay Transfer] Successfully completed transaction {}. TraceId: {}", transactionId, traceId);

            return PaymentResponse.builder()
                    .transactionId(transactionId)
                    .status("SUCCESS")
                    .amount(request.getAmount())
                    .currency(request.getCurrency() != null ? request.getCurrency() : "VND")
                    .senderAccountId(request.getSenderAccountId())
                    .receiverAccountId(request.getReceiverAccountId())
                    .traceId(traceId)
                    .spanId(spanId)
                    .timestamp(Instant.now())
                    .message("Chuyển tiền RikkeiPay thành công. Giao dịch được theo dõi bởi OpenTelemetry Distributed Tracing.")
                    .build();

        } catch (Exception ex) {
            log.error("[RikkeiPay Transfer] Error executing transaction {}: {}", transactionId, ex.getMessage(), ex);
            rootSpan.recordException(ex);
            rootSpan.setStatus(StatusCode.ERROR, ex.getMessage());
            rootSpan.setAttribute("payment.status", "FAILED");

            return PaymentResponse.builder()
                    .transactionId(transactionId)
                    .status("FAILED")
                    .amount(request.getAmount())
                    .currency(request.getCurrency())
                    .senderAccountId(request.getSenderAccountId())
                    .receiverAccountId(request.getReceiverAccountId())
                    .traceId(traceId)
                    .spanId(spanId)
                    .timestamp(Instant.now())
                    .message("Lỗi xử lý giao dịch: " + ex.getMessage())
                    .build();
        } finally {
            // End the root span - Span is placed into the bounded BatchSpanProcessor queue asynchronously
            rootSpan.end();
        }
    }

    private void validateAccounts(PaymentRequest request) {
        Span span = tracer.spanBuilder("rikkeipay.validate_accounts").startSpan();
        try (Scope scope = span.makeCurrent()) {
            span.setAttribute("validation.sender", request.getSenderAccountId());
            span.setAttribute("validation.receiver", request.getReceiverAccountId());
            span.addEvent("account_lookup_completed");
            Thread.sleep(15); // simulate DB lookup
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            span.end();
        }
    }

    private void performFraudDetection(PaymentRequest request, String transactionId) {
        Span span = tracer.spanBuilder("rikkeipay.fraud_detection").startSpan();
        try (Scope scope = span.makeCurrent()) {
            span.setAttribute("fraud.risk_score", 0.02);
            span.setAttribute("fraud.decision", "APPROVED");
            span.setAttribute("fraud.rule_engine_version", "v2.4");
            Thread.sleep(20); // simulate ML inference / rule engine
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            span.end();
        }
    }

    private void executeLedgerTransfer(PaymentRequest request, String transactionId) {
        Span span = tracer.spanBuilder("rikkeipay.core_ledger_transfer").startSpan();
        try (Scope scope = span.makeCurrent()) {
            span.setAttribute("ledger.debit_account", request.getSenderAccountId());
            span.setAttribute("ledger.credit_account", request.getReceiverAccountId());
            span.setAttribute("ledger.amount", request.getAmount().doubleValue());
            span.addEvent("debit_successful");
            span.addEvent("credit_successful");
            Thread.sleep(35); // simulate core banking DB commit
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            span.end();
        }
    }

    private void dispatchNotification(PaymentRequest request, String transactionId) {
        Span span = tracer.spanBuilder("rikkeipay.notification").startSpan();
        try (Scope scope = span.makeCurrent()) {
            span.setAttribute("notification.channel", "SMS_AND_PUSH");
            span.addEvent("notification_queued");
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            span.end();
        }
    }
}
