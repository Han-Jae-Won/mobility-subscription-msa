package com.mobility.subscription.domain.event;

import java.time.Instant;

import com.mobility.subscription.domain.SubscriptionId;

/** 구독 애그리거트가 상태를 바꿀 때 쌓는 도메인 이벤트. */
public sealed interface SubscriptionDomainEvent permits
        SubscriptionRequested, SubscriptionPaymentConfirmed, SubscriptionActivated,
        SubscriptionCancelled, SubscriptionTerminated {

    SubscriptionId subscriptionId();

    Instant occurredAt();
}
