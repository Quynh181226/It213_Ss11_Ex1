package com.example.ex1.service;

import com.example.ex1.model.ChatRequest;
import com.example.ex1.model.ChatResponse;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssistantService {

    private final Tracer tracer;
    
    @Autowired(required = false)
    private ChatClient.Builder chatClientBuilder;

    public ChatResponse chat(ChatRequest request) {
        log.info("[RikkeiPay AI Assistant] Received prompt from user {}: {}", request.getUserId(), request.getPrompt());

        Span span = tracer.spanBuilder("rikkeipay.ai_assistant.chat")
                .setAttribute("ai.user_id", request.getUserId() != null ? request.getUserId() : "guest")
                .setAttribute("ai.session_id", request.getSessionId() != null ? request.getSessionId() : "default-session")
                .setAttribute("ai.prompt.length", request.getPrompt() != null ? request.getPrompt().length() : 0)
                .setAttribute("ai.model", "gpt-4o-mini")
                .setAttribute("ai.vendor", "OpenAI / Spring AI")
                .startSpan();

        String traceId = span.getSpanContext().getTraceId();
        String spanId = span.getSpanContext().getSpanId();

        try (Scope scope = span.makeCurrent()) {
            String answer;
            if (chatClientBuilder != null) {
                try {
                    ChatClient client = chatClientBuilder.build();
                    answer = client.prompt()
                            .user(request.getPrompt())
                            .call()
                            .content();
                    span.setAttribute("ai.response.length", answer != null ? answer.length() : 0);
                    span.setStatus(StatusCode.OK);
                } catch (Exception ex) {
                    log.warn("[RikkeiPay AI Assistant] Direct Spring AI call fallback (simulated local response): {}", ex.getMessage());
                    answer = generateSimulatedAiResponse(request.getPrompt());
                    span.setAttribute("ai.fallback_used", true);
                    span.setStatus(StatusCode.OK);
                }
            } else {
                answer = generateSimulatedAiResponse(request.getPrompt());
                span.setAttribute("ai.fallback_used", true);
                span.setStatus(StatusCode.OK);
            }

            return ChatResponse.builder()
                    .reply(answer)
                    .model("gpt-4o-mini")
                    .traceId(traceId)
                    .spanId(spanId)
                    .timestamp(Instant.now())
                    .build();

        } catch (Exception ex) {
            log.error("[RikkeiPay AI Assistant] Error generating response: {}", ex.getMessage(), ex);
            span.recordException(ex);
            span.setStatus(StatusCode.ERROR, ex.getMessage());
            return ChatResponse.builder()
                    .reply("Xin lỗi, hệ thống RikkeiPay Assistant đang bận. Vui lòng thử lại sau.")
                    .model("error-fallback")
                    .traceId(traceId)
                    .spanId(spanId)
                    .timestamp(Instant.now())
                    .build();
        } finally {
            span.end();
        }
    }

    private String generateSimulatedAiResponse(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return "Xin chào quý khách! Tôi là RikkeiPay AI Assistant. Tôi có thể hỗ trợ quý khách kiểm tra số dư, chuyển tiền hoặc tra cứu lịch sử giao dịch.";
        }
        String lower = prompt.toLowerCase();
        if (lower.contains("chuyển") || lower.contains("transfer")) {
            return "RikkeiPay hỗ trợ chuyển tiền 24/7 tức thì Napas247 không mất phí. Quý khách có thể gọi API /api/v1/payment/transfer để thực hiện giao dịch.";
        }
        if (lower.contains("hạn mức") || lower.contains("limit")) {
            return "Hạn mức giao dịch tiêu chuẩn RikkeiPay là 500,000,000 VND / ngày đối với tài khoản xác thực sinh trắc học.";
        }
        return "RikkeiPay Assistant đã ghi nhận yêu cầu: '" + prompt + "'. Mọi giao dịch và tương tác đều được giám sát phân tán qua OpenTelemetry & Langfuse an toàn.";
    }
}
