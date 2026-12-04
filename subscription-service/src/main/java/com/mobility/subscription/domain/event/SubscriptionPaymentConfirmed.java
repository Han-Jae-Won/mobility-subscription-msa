package com.mobility.subscription.domain.event;

import java.time.Instant;

import com.mobility.subscription.domain.SubscriptionId;

public record SubscriptionPaymentConfirmed(SubscriptionId subscriptionId, String paymentId, Instant occurredAt)
        implements SubscriptionDomainEvent {
}
