package com.mobility.subscription.application.port.out;

import java.util.Optional;

import com.mobility.subscription.application.query.SubscriptionView;

public interface SubscriptionViewCache {

    Optional<SubscriptionView> get(String subscriptionId);

    void put(SubscriptionView view);

    void evict(String subscriptionId);
}
