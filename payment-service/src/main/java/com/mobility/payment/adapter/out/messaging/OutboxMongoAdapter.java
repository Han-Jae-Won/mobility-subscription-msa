package com.mobility.payment.adapter.out.messaging;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import com.mobility.events.EventEnvelope;
import com.mobility.payment.application.port.out.EventOutbox;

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
    public void append(String topic, String key, Object integrationEvent) {
        String type = integrationEvent.getClass().getSimpleName();
        EventEnvelope<Object> envelope = EventEnvelope.of(type, key, integrationEvent);
        mongo.insert(new OutboxMessage(envelope.eventId(), topic, key, type, codec.encode(envelope),
                envelope.occurredAt(), null));
    }
}
