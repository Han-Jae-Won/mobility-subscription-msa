package com.mobility.subscription.domain;

import java.util.Objects;
import java.util.UUID;

public record SubscriptionId(String value) {
    public SubscriptionId {
        Objects.requireNonNull(value, "subscriptionId");
    }

    public static SubscriptionId newId() {
        return new SubscriptionId(UUID.randomUUID().toString());
    }

    @Override
    public String toString() {
        return value;
    }
}
