package com.mobility.payment.adapter.out.persistence;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import com.mobility.payment.application.port.out.PaymentRepository;
import com.mobility.payment.domain.Payment;
import com.mobility.payment.domain.PaymentStatus;

@Component
class PaymentMongoAdapter implements PaymentRepository {

    @Document("payments")
    record PaymentDocument(@Id String id, @Indexed String subscriptionId, BigDecimal amount, String status,
                           String failureReason, Instant approvedAt, Instant refundedAt) {
    }

    private final MongoTemplate mongo;

    PaymentMongoAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Optional<Payment> findBySubscriptionId(String subscriptionId) {
        return findAllBySubscriptionId(subscriptionId).stream().findFirst();
    }

    @Override
    public List<Payment> findAllBySubscriptionId(String subscriptionId) {
        return mongo.find(Query.query(Criteria.where("subscriptionId").is(subscriptionId)), PaymentDocument.class)
                .stream()
                .map(d -> Payment.reconstitute(d.id(), d.subscriptionId(), d.amount(), PaymentStatus.valueOf(d.status()),
                        d.failureReason(), d.approvedAt(), d.refundedAt()))
                .toList();
    }

    @Override
    public void save(Payment p) {
        mongo.save(new PaymentDocument(p.id(), p.subscriptionId(), p.amount(), p.status().name(), p.failureReason(),
                p.approvedAt(), p.refundedAt()));
    }
}
