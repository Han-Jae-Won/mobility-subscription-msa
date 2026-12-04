package com.mobility.payment.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** 결제 애그리거트. 구독 한 건당 결제 한 건 (데모에서는 선결제). */
public class Payment {

    private final String id;
    private final String subscriptionId;
    private final BigDecimal amount;
    private PaymentStatus status;
    private final String failureReason;
    private final Instant approvedAt;
    private Instant refundedAt;

    private Payment(String id, String subscriptionId, BigDecimal amount, PaymentStatus status, String failureReason,
                    Instant approvedAt, Instant refundedAt) {
        this.id = Objects.requireNonNull(id);
        this.subscriptionId = Objects.requireNonNull(subscriptionId);
        this.amount = Objects.requireNonNull(amount);
        this.status = Objects.requireNonNull(status);
        this.failureReason = failureReason;
        this.approvedAt = approvedAt;
        this.refundedAt = refundedAt;
    }

    public static Payment approved(String subscriptionId, BigDecimal amount, Instant at) {
        return new Payment(UUID.randomUUID().toString(), subscriptionId, amount, PaymentStatus.APPROVED, null, at, null);
    }

    public static Payment declined(String subscriptionId, BigDecimal amount, String reason) {
        return new Payment(UUID.randomUUID().toString(), subscriptionId, amount, PaymentStatus.DECLINED, reason, null, null);
    }

    public static Payment reconstitute(String id, String subscriptionId, BigDecimal amount, PaymentStatus status,
                                       String failureReason, Instant approvedAt, Instant refundedAt) {
        return new Payment(id, subscriptionId, amount, status, failureReason, approvedAt, refundedAt);
    }

    /** 보상 트랜잭션: 승인된 결제만 환불할 수 있다. */
    public void refund(Instant at) {
        if (status != PaymentStatus.APPROVED) {
            throw new IllegalStateException(status + " 상태의 결제는 환불할 수 없습니다");
        }
        this.status = PaymentStatus.REFUNDED;
        this.refundedAt = at;
    }

    public String id() { return id; }
    public String subscriptionId() { return subscriptionId; }
    public BigDecimal amount() { return amount; }
    public PaymentStatus status() { return status; }
    public String failureReason() { return failureReason; }
    public Instant approvedAt() { return approvedAt; }
    public Instant refundedAt() { return refundedAt; }
}
