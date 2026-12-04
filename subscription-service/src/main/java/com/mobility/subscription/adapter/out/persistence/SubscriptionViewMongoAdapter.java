package com.mobility.subscription.adapter.out.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.annotation.Id;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import com.mobility.subscription.application.port.out.SubscriptionViewStore;
import com.mobility.subscription.application.query.SubscriptionView;

/** 조회 모델 저장소. 쓰기 모델(subscriptions)과 다른 컬렉션을 쓴다. */
@Component
class SubscriptionViewMongoAdapter implements SubscriptionViewStore {

    @Document("subscription_views")
    record ViewDocument(@Id String id, @Indexed String memberId, SubscriptionView view) {
    }

    private final MongoTemplate mongo;

    SubscriptionViewMongoAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Optional<SubscriptionView> findById(String subscriptionId) {
        return Optional.ofNullable(mongo.findById(subscriptionId, ViewDocument.class)).map(ViewDocument::view);
    }

    @Override
    public List<SubscriptionView> findByMemberId(String memberId) {
        Query query = Query.query(Criteria.where("memberId").is(memberId))
                .with(Sort.by(Sort.Direction.DESC, "view.updatedAt"));
        return mongo.find(query, ViewDocument.class).stream().map(ViewDocument::view).toList();
    }

    @Override
    public void save(SubscriptionView view) {
        mongo.save(new ViewDocument(view.subscriptionId(), view.memberId(), view));
    }
}
