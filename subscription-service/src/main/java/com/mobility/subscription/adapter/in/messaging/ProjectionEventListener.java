package com.mobility.subscription.adapter.in.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.mobility.events.Topics;
import com.mobility.events.payment.PaymentEvents.PaymentRefunded;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionActivated;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionCancelled;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionPaymentConfirmed;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionRequested;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionTerminated;
import com.mobility.subscription.adapter.out.messaging.EventCodec;
import com.mobility.subscription.adapter.out.messaging.EventCodec.Decoded;
import com.mobility.subscription.application.port.in.SubscriptionProjectionUseCase;

/**
 * CQRS 읽기 쪽 입력. 구독 서비스가 직접 발행한 이벤트도 Kafka를 거쳐 받아서 조회 모델을 만든다.
 * 쓰기와 읽기가 같은 이벤트 흐름을 보므로, 다른 서비스의 조회 모델도 같은 방식으로 만들 수 있다.
 */
@Component
class ProjectionEventListener {

    private static final Logger log = LoggerFactory.getLogger(ProjectionEventListener.class);

    private final SubscriptionProjectionUseCase projection;
    private final EventCodec codec;

    ProjectionEventListener(SubscriptionProjectionUseCase projection, EventCodec codec) {
        this.projection = projection;
        this.codec = codec;
    }

    @KafkaListener(topics = {Topics.SUBSCRIPTION_EVENTS, Topics.PAYMENT_EVENTS}, groupId = "subscription-projection")
    void on(String message) {
        Decoded d = codec.decode(message);
        switch (d.type()) {
            case "SubscriptionRequested" -> projection.on(d.eventId(), codec.payload(d, SubscriptionRequested.class));
            case "SubscriptionPaymentConfirmed" ->
                    projection.on(d.eventId(), codec.payload(d, SubscriptionPaymentConfirmed.class));
            case "SubscriptionActivated" -> projection.on(d.eventId(), codec.payload(d, SubscriptionActivated.class));
            case "SubscriptionCancelled" -> projection.on(d.eventId(), codec.payload(d, SubscriptionCancelled.class));
            case "SubscriptionTerminated" -> projection.on(d.eventId(), codec.payload(d, SubscriptionTerminated.class));
            case "PaymentRefunded" -> projection.on(d.eventId(), codec.payload(d, PaymentRefunded.class));
            default -> log.trace("ignored {}", d.type());
        }
    }
}
