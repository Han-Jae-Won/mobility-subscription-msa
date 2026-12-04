package com.mobility.payment.adapter.out.messaging;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.mobility.payment.adapter.out.messaging.OutboxMongoAdapter.OutboxMessage;

/** 미발행 Outbox 메시지를 오래된 순으로 Kafka에 보낸다 (at-least-once). */
@Component
class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final MongoTemplate mongo;
    private final KafkaTemplate<String, String> kafka;

    OutboxRelay(MongoTemplate mongo, KafkaTemplate<String, String> kafka) {
        this.mongo = mongo;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelayString = "${outbox.relay.interval-ms:500}")
    void relay() {
        Query pending = Query.query(Criteria.where("publishedAt").isNull()).with(Sort.by("createdAt")).limit(100);
        for (OutboxMessage message : mongo.find(pending, OutboxMessage.class)) {
            try {
                kafka.send(message.topic(), message.key(), message.payload()).get(5, TimeUnit.SECONDS);
                mongo.save(message.published(Instant.now()));
                log.info("published {} for subscription {}", message.type(), message.key());
            } catch (Exception e) {
                log.warn("outbox publish failed, retrying later: {}", e.getMessage());
                return;
            }
        }
    }
}
