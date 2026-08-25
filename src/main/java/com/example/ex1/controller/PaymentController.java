package com.example.ex1.controller;

import com.example.ex1.model.PaymentRequest;
import com.example.ex1.model.PaymentResponse;
import com.example.ex1.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/transfer")
    public ResponseEntity<PaymentResponse> transfer(@RequestBody PaymentRequest request) {
        log.info("Received transfer request from {} to {} amount {}",
                request.getSenderAccountId(), request.getReceiverAccountId(), request.getAmount());
        PaymentResponse response = paymentService.processTransfer(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/quick-demo")
    public ResponseEntity<PaymentResponse> quickDemo(
            @RequestParam(defaultValue = "ACC-SENDER-8888") String sender,
            @RequestParam(defaultValue = "ACC-RECEIVER-9999") String receiver,
            @RequestParam(defaultValue = "500000") BigDecimal amount) {

        PaymentRequest request = PaymentRequest.builder()
                .senderAccountId(sender)
                .receiverAccountId(receiver)
                .amount(amount)
                .currency("VND")
                .customerId("CUST-VIP-001")
                .message("RikkeiPay Quick Transfer Demo Tracing")
                .build();

        PaymentResponse response = paymentService.processTransfer(request);
        return ResponseEntity.ok(response);
    }
}
