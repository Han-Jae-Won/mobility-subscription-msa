package com.mobility.subscription.application.port.out;

import java.util.Optional;

import com.mobility.subscription.domain.Subscription;
import com.mobility.subscription.domain.SubscriptionId;

public interface SubscriptionRepository {

    Optional<Subscription> findById(SubscriptionId id);

    /** 낙관적 락: 다른 트랜잭션이 먼저 바꿨으면 실패한다. */
    void save(Subscription subscription);
}
