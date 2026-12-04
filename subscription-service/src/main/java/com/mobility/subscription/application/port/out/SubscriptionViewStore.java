package com.mobility.subscription.application.port.out;

import java.util.List;
import java.util.Optional;

import com.mobility.subscription.application.query.SubscriptionView;

public interface SubscriptionViewStore {

    Optional<SubscriptionView> findById(String subscriptionId);

    List<SubscriptionView> findByMemberId(String memberId);

    void save(SubscriptionView view);
}
