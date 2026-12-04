package com.mobility.subscription.adapter.out.persistence;

import java.util.Optional;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import com.mobility.subscription.application.port.out.SubscriptionRepository;
import com.mobility.subscription.domain.MemberId;
import com.mobility.subscription.domain.Money;
import com.mobility.subscription.domain.PlanId;
import com.mobility.subscription.domain.Subscription;
import com.mobility.subscription.domain.SubscriptionId;
import com.mobility.subscription.domain.SubscriptionPeriod;
import com.mobility.subscription.domain.SubscriptionStatus;

@Component
class SubscriptionMongoAdapter implements SubscriptionRepository {

    private final MongoTemplate mongo;

    SubscriptionMongoAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Optional<Subscription> findById(SubscriptionId id) {
        return Optional.ofNullable(mongo.findById(id.value(), SubscriptionDocument.class)).map(this::toDomain);
    }

    @Override
    public void save(Subscription s) {
        // @Version 필드로 낙관적 락. 버전이 어긋나면 OptimisticLockingFailureException.
        mongo.save(toDocument(s));
    }

    private SubscriptionDocument toDocument(Subscription s) {
        var period = s.period();
        return new SubscriptionDocument(s.id().value(), s.memberId().value(), s.planId().value(), s.planName(),
                s.monthlyFee().amount(), s.months(), s.requestedAt(), s.status().name(), s.paymentId(),
                s.vehicleId(), period == null ? null : period.startDate(), period == null ? null : period.endDate(),
                s.cancelReason(), s.version());
    }

    private Subscription toDomain(SubscriptionDocument d) {
        SubscriptionPeriod period = d.startDate() == null ? null : new SubscriptionPeriod(d.startDate(), d.endDate());
        return Subscription.reconstitute(new SubscriptionId(d.id()), new MemberId(d.memberId()),
                new PlanId(d.planId()), d.planName(), new Money(d.monthlyFee()), d.months(), d.requestedAt(),
                SubscriptionStatus.valueOf(d.status()), d.paymentId(), d.vehicleId(), period, d.cancelReason(),
                d.version());
    }
}
