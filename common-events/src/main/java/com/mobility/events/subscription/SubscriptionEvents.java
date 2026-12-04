package com.mobility.events.subscription;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 구독 서비스가 subscription.events 토픽에 발행하는 통합 이벤트. */
public final class SubscriptionEvents {

    private SubscriptionEvents() {
    }

    /** 구독 신청됨. 결제 서비스가 결제를, 차량 서비스가 배정할 차종 등급을 알기 위해 구독한다. */
    public record SubscriptionRequested(
            String subscriptionId,
            String memberId,
            String planId,
            String planName,
            String vehicleGrade,
            BigDecimal monthlyFee,
            int months,
            BigDecimal totalAmount
    ) {
    }

    /** 결제가 확인되어 구독이 PAID가 됨 (조회 모델 갱신용). */
    public record SubscriptionPaymentConfirmed(String subscriptionId, String paymentId) {
    }

    /** 차량 배정이 끝나 이용이 시작됨. */
    public record SubscriptionActivated(String subscriptionId, String vehicleId, LocalDate startDate, LocalDate endDate) {
    }

    /** 결제 실패나 차량 배정 실패로 구독이 취소됨. */
    public record SubscriptionCancelled(String subscriptionId, String reason) {
    }

    /** 이용 중인 구독이 해지됨. 차량 서비스가 차량을 반납 처리한다. */
    public record SubscriptionTerminated(String subscriptionId, String vehicleId) {
    }
}
