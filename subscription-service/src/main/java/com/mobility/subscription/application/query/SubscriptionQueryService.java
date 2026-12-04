package com.mobility.subscription.application.query;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.mobility.subscription.application.port.in.GetPlansQuery;
import com.mobility.subscription.application.port.in.GetSubscriptionQuery;
import com.mobility.subscription.application.port.out.PlanRepository;
import com.mobility.subscription.application.port.out.SubscriptionViewCache;
import com.mobility.subscription.application.port.out.SubscriptionViewStore;
import com.mobility.subscription.domain.Plan;

/** 조회는 애그리거트가 아닌 조회 모델만 읽는다. 단건 조회는 Cache-Aside로 Redis를 먼저 본다. */
@Service
public class SubscriptionQueryService implements GetSubscriptionQuery, GetPlansQuery {

    private final SubscriptionViewStore store;
    private final SubscriptionViewCache cache;
    private final PlanRepository plans;

    public SubscriptionQueryService(SubscriptionViewStore store, SubscriptionViewCache cache, PlanRepository plans) {
        this.store = store;
        this.cache = cache;
        this.plans = plans;
    }

    @Override
    public Optional<Result> findById(String subscriptionId) {
        Optional<SubscriptionView> cached = cache.get(subscriptionId);
        if (cached.isPresent()) {
            return Optional.of(new Result(cached.get(), true));
        }
        return store.findById(subscriptionId).map(view -> {
            cache.put(view);
            return new Result(view, false);
        });
    }

    @Override
    public List<SubscriptionView> findByMember(String memberId) {
        return store.findByMemberId(memberId);
    }

    @Override
    public List<Plan> plans() {
        return plans.findAll();
    }
}
