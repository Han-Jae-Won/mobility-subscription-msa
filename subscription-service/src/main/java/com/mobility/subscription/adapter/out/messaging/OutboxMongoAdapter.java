package com.mobility.subscription.adapter.out.messaging;

import java.time.Instant;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import com.mobility.events.EventEnvelope;
import com.mobility.events.Topics;
import com.mobility.subscription.application.port.out.EventOutbox;
import com.mobility.subscription.domain.event.SubscriptionDomainEvent;

/** 도메인 이벤트를 outbox 컬렉션에 기록한다. 애그리거트 저장과 같은 MongoDB 트랜잭션에 묶인다. */
@Component
class OutboxMongoAdapter implements EventOutbox {

    @Document("outbox")
    record OutboxMessage(@Id String id, String topic, String key, String type, String payload,
                         @Indexed Instant createdAt, @Indexed Instant publishedAt) {

        OutboxMessage published(Instant at) {
            return new OutboxMessage(id, topic, key, type, payload, createdAt, at);
        }
    }

    private final MongoTemplate mongo;
    private final EventCodec codec;

    OutboxMongoAdapter(MongoTemplate mongo, EventCodec codec) {
        this.mongo = mongo;
        this.codec = codec;
    }

    @Override
    public void append(List<SubscriptionDomainEvent> events) {
        for (SubscriptionDomainEvent event : events) {
            Object integrationEvent = IntegrationEventMapper.toIntegrationEvent(event);
            String type = integrationEvent.getClass().getSimpleName();
            String key = event.subscriptionId().value();
            EventEnvelope<Object> envelope = EventEnvelope.of(type, key, integrationEvent);
            mongo.insert(new OutboxMessage(envelope.eventId(), Topics.SUBSCRIPTION_EVENTS, key, type,
                    codec.encode(envelope), envelope.occurredAt(), null));
        }
    }
}
