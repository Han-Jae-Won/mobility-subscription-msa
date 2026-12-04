package com.mobility.subscription.adapter.out.persistence;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

/** 쓰기 모델 저장 형식. 도메인 객체와 분리해 도메인이 MongoDB를 모르게 한다. */
@Document("subscriptions")
public record SubscriptionDocument(
        @Id String id,
        String memberId,
        String planId,
        String planName,
        BigDecimal monthlyFee,
        int months,
        Instant requestedAt,
        String status,
        String paymentId,
        String vehicleId,
        LocalDate startDate,
        LocalDate endDate,
        String cancelReason,
        @Version Long version
) {
}
