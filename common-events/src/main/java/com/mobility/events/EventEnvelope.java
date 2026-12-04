package com.mobility.events;

import java.time.Instant;
import java.util.UUID;

/**
 * 모든 Kafka 메시지가 쓰는 공통 봉투.
 * 소비자는 eventId로 중복을 걸러낸다(멱등 소비).
 */
public record EventEnvelope<T>(
        String eventId,
        String type,
        String aggregateId,
        Instant occurredAt,
        T payload
) {
    public static <T> EventEnvelope<T> of(String type, String aggregateId, T payload) {
        return new EventEnvelope<>(UUID.randomUUID().toString(), type, aggregateId, Instant.now(), payload);
    }
}
