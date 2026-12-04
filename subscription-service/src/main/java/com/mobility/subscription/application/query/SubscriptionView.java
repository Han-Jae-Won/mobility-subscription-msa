package com.mobility.subscription.application.query;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * 조회 모델. 조회 한 번에 필요한 정보를 모두 담아 두어 다른 서비스를 호출하지 않는다.
 * 이벤트를 받을 때마다 with* 메서드로 새 값을 만든다.
 */
public record SubscriptionView(
        String subscriptionId,
        String memberId,
        String planId,
        String planName,
        String vehicleGrade,
        BigDecimal monthlyFee,
        int months,
        BigDecimal totalAmount,
        String status,
        String paymentId,
        boolean refunded,
        String vehicleId,
        LocalDate startDate,
        LocalDate endDate,
        String cancelReason,
        Instant updatedAt
) {
    public SubscriptionView paid(String paymentId, Instant at) {
        return new SubscriptionView(subscriptionId, memberId, planId, planName, vehicleGrade, monthlyFee, months,
                totalAmount, "PAID", paymentId, refunded, vehicleId, startDate, endDate, cancelReason, at);
    }

    public SubscriptionView activated(String vehicleId, LocalDate start, LocalDate end, Instant at) {
        return new SubscriptionView(subscriptionId, memberId, planId, planName, vehicleGrade, monthlyFee, months,
                totalAmount, "ACTIVE", paymentId, refunded, vehicleId, start, end, cancelReason, at);
    }

    public SubscriptionView cancelled(String reason, Instant at) {
        return new SubscriptionView(subscriptionId, memberId, planId, planName, vehicleGrade, monthlyFee, months,
                totalAmount, "CANCELLED", paymentId, refunded, vehicleId, startDate, endDate, reason, at);
    }

    public SubscriptionView terminated(Instant at) {
        return new SubscriptionView(subscriptionId, memberId, planId, planName, vehicleGrade, monthlyFee, months,
                totalAmount, "TERMINATED", paymentId, refunded, vehicleId, startDate, endDate, cancelReason, at);
    }

    public SubscriptionView refunded(Instant at) {
        return new SubscriptionView(subscriptionId, memberId, planId, planName, vehicleGrade, monthlyFee, months,
                totalAmount, status, paymentId, true, vehicleId, startDate, endDate, cancelReason, at);
    }
}
