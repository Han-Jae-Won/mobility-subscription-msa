package com.mobility.subscription.adapter.out.messaging;

import com.mobility.events.subscription.SubscriptionEvents;
import com.mobility.subscription.domain.event.SubscriptionActivated;
import com.mobility.subscription.domain.event.SubscriptionCancelled;
import com.mobility.subscription.domain.event.SubscriptionDomainEvent;
import com.mobility.subscription.domain.event.SubscriptionPaymentConfirmed;
import com.mobility.subscription.domain.event.SubscriptionRequested;
import com.mobility.subscription.domain.event.SubscriptionTerminated;

/**
 * 도메인 이벤트 → 통합 이벤트(외부 계약) 변환.
 * 도메인 모델이 바뀌어도 외부에 나가는 이벤트 스키마는 여기서 지킨다.
 */
final class IntegrationEventMapper {

    private IntegrationEventMapper() {
    }

    static Object toIntegrationEvent(SubscriptionDomainEvent event) {
        return switch (event) {
            case SubscriptionRequested e -> new SubscriptionEvents.SubscriptionRequested(
                    e.subscriptionId().value(), e.memberId().value(), e.plan().id().value(), e.plan().name(),
                    e.plan().vehicleGrade(), e.plan().monthlyFee().amount(), e.months(), e.totalAmount().amount());
            case SubscriptionPaymentConfirmed e -> new SubscriptionEvents.SubscriptionPaymentConfirmed(
                    e.subscriptionId().value(), e.paymentId());
            case SubscriptionActivated e -> new SubscriptionEvents.SubscriptionActivated(
                    e.subscriptionId().value(), e.vehicleId(), e.period().startDate(), e.period().endDate());
            case SubscriptionCancelled e -> new SubscriptionEvents.SubscriptionCancelled(
                    e.subscriptionId().value(), e.reason());
            case SubscriptionTerminated e -> new SubscriptionEvents.SubscriptionTerminated(
                    e.subscriptionId().value(), e.vehicleId());
        };
    }
}
