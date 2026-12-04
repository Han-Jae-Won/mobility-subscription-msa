package com.mobility.events.payment;

import java.math.BigDecimal;

/** 결제 서비스가 payment.events 토픽에 발행하는 통합 이벤트. */
public final class PaymentEvents {

    private PaymentEvents() {
    }

    public record PaymentCompleted(String subscriptionId, String paymentId, BigDecimal amount) {
    }

    public record PaymentFailed(String subscriptionId, String reason) {
    }

    public record PaymentRefunded(String subscriptionId, String paymentId) {
    }
}
