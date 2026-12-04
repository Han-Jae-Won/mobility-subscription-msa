package com.mobility.subscription.domain.event;

import java.time.Instant;

import com.mobility.subscription.domain.MemberId;
import com.mobility.subscription.domain.Money;
import com.mobility.subscription.domain.Plan;
import com.mobility.subscription.domain.SubscriptionId;

public record SubscriptionRequested(SubscriptionId subscriptionId, MemberId memberId, Plan plan, int months, Money totalAmount, Instant occurredAt)
        implements SubscriptionDomainEvent {
}
