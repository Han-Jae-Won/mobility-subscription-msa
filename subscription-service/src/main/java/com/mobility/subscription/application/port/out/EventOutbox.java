package com.mobility.subscription.application.port.out;

import java.util.List;

import com.mobility.subscription.domain.event.SubscriptionDomainEvent;

/**
 * 도메인 이벤트를 애그리거트 저장과 같은 트랜잭션에서 기록한다.
 * 실제 Kafka 발행은 Outbox 릴레이가 따로 한다 (Transactional Outbox 패턴).
 */
public interface EventOutbox {

    void append(List<SubscriptionDomainEvent> events);
}
