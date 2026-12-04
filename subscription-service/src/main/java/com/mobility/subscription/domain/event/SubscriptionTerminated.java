package com.mobility.subscription.domain.event;

import java.time.Instant;

import com.mobility.subscription.domain.SubscriptionId;

public record SubscriptionTerminated(SubscriptionId subscriptionId, String vehicleId, Instant occurredAt)
        implements SubscriptionDomainEvent {
}
