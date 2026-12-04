package com.mobility.subscription.adapter.in.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.mobility.events.Topics;
import com.mobility.events.payment.PaymentEvents.PaymentCompleted;
import com.mobility.events.payment.PaymentEvents.PaymentFailed;
import com.mobility.events.vehicle.VehicleEvents.VehicleAssigned;
import com.mobility.events.vehicle.VehicleEvents.VehicleAssignmentFailed;
import com.mobility.subscription.adapter.out.messaging.EventCodec;
import com.mobility.subscription.adapter.out.messaging.EventCodec.Decoded;
import com.mobility.subscription.application.port.in.SubscriptionSagaUseCase;

/** 결제, 차량 서비스 이벤트를 받아 구독 애그리거트의 Saga 단계를 진행한다. */
@Component
class SagaEventListener {

    private static final Logger log = LoggerFactory.getLogger(SagaEventListener.class);

    private final SubscriptionSagaUseCase saga;
    private final EventCodec codec;

    SagaEventListener(SubscriptionSagaUseCase saga, EventCodec codec) {
        this.saga = saga;
        this.codec = codec;
    }

    @KafkaListener(topics = {Topics.PAYMENT_EVENTS, Topics.VEHICLE_EVENTS}, groupId = "subscription-saga")
    void on(String message) {
        Decoded d = codec.decode(message);
        switch (d.type()) {
            case "PaymentCompleted" -> {
                var e = codec.payload(d, PaymentCompleted.class);
                saga.onPaymentCompleted(d.eventId(), e.subscriptionId(), e.paymentId());
            }
            case "PaymentFailed" -> {
                var e = codec.payload(d, PaymentFailed.class);
                saga.onPaymentFailed(d.eventId(), e.subscriptionId(), e.reason());
            }
            case "VehicleAssigned" -> {
                var e = codec.payload(d, VehicleAssigned.class);
                saga.onVehicleAssigned(d.eventId(), e.subscriptionId(), e.vehicleId());
            }
            case "VehicleAssignmentFailed" -> {
                var e = codec.payload(d, VehicleAssignmentFailed.class);
                saga.onVehicleAssignmentFailed(d.eventId(), e.subscriptionId(), e.reason());
            }
            default -> log.debug("ignored {}", d.type());
        }
    }
}
