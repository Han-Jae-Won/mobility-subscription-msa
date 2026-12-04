package com.mobility.subscription.domain.event;

import java.time.Instant;

import com.mobility.subscription.domain.SubscriptionPeriod;
import com.mobility.subscription.domain.SubscriptionId;

public record SubscriptionActivated(SubscriptionId subscriptionId, String vehicleId, SubscriptionPeriod period, Instant occurredAt)
        implements SubscriptionDomainEvent {
}
