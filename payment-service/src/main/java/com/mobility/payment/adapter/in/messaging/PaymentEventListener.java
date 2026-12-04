package com.mobility.payment.adapter.in.messaging;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.mobility.events.Topics;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionRequested;
import com.mobility.events.vehicle.VehicleEvents.VehicleAssignmentFailed;
import com.mobility.payment.adapter.out.messaging.EventCodec;
import com.mobility.payment.adapter.out.messaging.EventCodec.Decoded;
import com.mobility.payment.application.port.in.PaymentSagaUseCase;

@Component
class PaymentEventListener {

    private final PaymentSagaUseCase saga;
    private final EventCodec codec;

    PaymentEventListener(PaymentSagaUseCase saga, EventCodec codec) {
        this.saga = saga;
        this.codec = codec;
    }

    @KafkaListener(topics = {Topics.SUBSCRIPTION_EVENTS, Topics.VEHICLE_EVENTS}, groupId = "payment-service")
    void on(String message) {
        Decoded d = codec.decode(message);
        switch (d.type()) {
            case "SubscriptionRequested" -> {
                var e = codec.payload(d, SubscriptionRequested.class);
                saga.pay(d.eventId(), e.subscriptionId(), e.totalAmount());
            }
            case "VehicleAssignmentFailed" -> {
                var e = codec.payload(d, VehicleAssignmentFailed.class);
                saga.refund(d.eventId(), e.subscriptionId());
            }
            default -> {
            }
        }
    }
}
