package com.mobility.subscription.domain.event;

import java.time.Instant;

import com.mobility.subscription.domain.SubscriptionId;

public record SubscriptionCancelled(SubscriptionId subscriptionId, String reason, Instant occurredAt)
        implements SubscriptionDomainEvent {
}
