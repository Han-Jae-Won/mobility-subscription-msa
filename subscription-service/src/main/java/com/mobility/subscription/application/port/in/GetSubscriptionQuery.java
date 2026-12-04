package com.mobility.subscription.application.port.in;

import java.util.List;
import java.util.Optional;

import com.mobility.subscription.application.query.SubscriptionView;

public interface GetSubscriptionQuery {

    Optional<Result> findById(String subscriptionId);

    List<SubscriptionView> findByMember(String memberId);

    /** fromCache: Redis에서 바로 읽었는지 (데모에서 X-Cache 헤더로 보여준다). */
    record Result(SubscriptionView view, boolean fromCache) {
    }
}
