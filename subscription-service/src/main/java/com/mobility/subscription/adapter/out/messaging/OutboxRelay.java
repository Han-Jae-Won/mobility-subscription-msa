package com.mobility.subscription.adapter.out.messaging;

import java.time.Instant;
import java.util.List;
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

import com.mobility.subscription.adapter.out.messaging.OutboxMongoAdapter.OutboxMessage;

/**
 * Outbox 릴레이: 아직 발행하지 않은 메시지를 오래된 순으로 Kafka에 보내고 발행 시각을 기록한다.
 * 발행 직후 죽으면 같은 메시지를 다시 보낼 수 있으므로(at-least-once) 소비자는 eventId로 중복을 거른다.
 */
@Component
class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
    private static final int BATCH_SIZE = 100;

    private final MongoTemplate mongo;
    private final KafkaTemplate<String, String> kafka;

    OutboxRelay(MongoTemplate mongo, KafkaTemplate<String, String> kafka) {
        this.mongo = mongo;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelayString = "${outbox.relay.interval-ms:500}")
    void relay() {
        Query pending = Query.query(Criteria.where("publishedAt").isNull())
                .with(Sort.by("createdAt")).limit(BATCH_SIZE);
        List<OutboxMessage> messages = mongo.find(pending, OutboxMessage.class);
        for (OutboxMessage message : messages) {
            try {
                kafka.send(message.topic(), message.key(), message.payload()).get(5, TimeUnit.SECONDS);
                mongo.save(message.published(Instant.now()));
                log.info("published {} for subscription {}", message.type(), message.key());
            } catch (Exception e) {
                // 순서를 지키기 위해 실패하면 이번 배치를 멈추고 다음 주기에 다시 시도한다.
                log.warn("outbox publish failed, retrying later: {}", e.getMessage());
                return;
            }
        }
    }
}
