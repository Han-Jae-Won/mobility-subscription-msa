package com.mobility.payment.adapter.in.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mobility.payment.application.port.out.PaymentRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "결제")
@RestController
class PaymentController {

    private final PaymentRepository payments;

    PaymentController(PaymentRepository payments) {
        this.payments = payments;
    }

    record PaymentResponse(String paymentId, String subscriptionId, BigDecimal amount, String status,
                           String failureReason, Instant approvedAt, Instant refundedAt) {
    }

    @Operation(summary = "구독의 결제 내역")
    @GetMapping("/api/payments")
    List<PaymentResponse> payments(@RequestParam String subscriptionId) {
        return payments.findAllBySubscriptionId(subscriptionId).stream()
                .map(p -> new PaymentResponse(p.id(), p.subscriptionId(), p.amount(), p.status().name(),
                        p.failureReason(), p.approvedAt(), p.refundedAt()))
                .toList();
    }
}
