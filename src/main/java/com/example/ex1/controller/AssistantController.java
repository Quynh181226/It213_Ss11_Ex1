package com.example.ex1.controller;

import com.example.ex1.model.ChatRequest;
import com.example.ex1.model.ChatResponse;
import com.example.ex1.service.AssistantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/assistant")
@RequiredArgsConstructor
public class AssistantController {

    private final AssistantService assistantService;

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        log.info("Received AI chat request from user: {}", request.getUserId());
        ChatResponse response = assistantService.chat(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/ask")
    public ResponseEntity<ChatResponse> ask(
            @RequestParam(defaultValue = "Làm sao để chuyển tiền qua RikkeiPay?") String prompt,
            @RequestParam(defaultValue = "user-123") String userId) {

        ChatRequest request = ChatRequest.builder()
                .userId(userId)
                .prompt(prompt)
                .sessionId("session-" + System.currentTimeMillis())
                .build();

        return ResponseEntity.ok(assistantService.chat(request));
    }
}
