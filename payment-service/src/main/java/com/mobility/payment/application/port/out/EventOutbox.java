package com.mobility.payment.application.port.out;

/** 통합 이벤트를 유스케이스 트랜잭션 안에서 Outbox에 기록한다. 발행은 릴레이가 한다. */
public interface EventOutbox {

    void append(String topic, String key, Object integrationEvent);
}
