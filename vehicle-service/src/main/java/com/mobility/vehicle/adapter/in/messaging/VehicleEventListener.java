package com.mobility.vehicle.adapter.in.messaging;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.mobility.events.Topics;
import com.mobility.events.payment.PaymentEvents.PaymentCompleted;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionRequested;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionTerminated;
import com.mobility.vehicle.adapter.out.messaging.EventCodec;
import com.mobility.vehicle.adapter.out.messaging.EventCodec.Decoded;
import com.mobility.vehicle.application.port.in.VehicleSagaUseCase;

@Component
class VehicleEventListener {

    private final VehicleSagaUseCase saga;
    private final EventCodec codec;

    VehicleEventListener(VehicleSagaUseCase saga, EventCodec codec) {
        this.saga = saga;
        this.codec = codec;
    }

    @KafkaListener(topics = {Topics.SUBSCRIPTION_EVENTS, Topics.PAYMENT_EVENTS}, groupId = "vehicle-service")
    void on(String message) {
        Decoded d = codec.decode(message);
        switch (d.type()) {
            case "SubscriptionRequested" -> {
                var e = codec.payload(d, SubscriptionRequested.class);
                saga.rememberRequest(d.eventId(), e.subscriptionId(), e.vehicleGrade());
            }
            case "PaymentCompleted" -> saga.assign(d.eventId(), codec.payload(d, PaymentCompleted.class).subscriptionId());
            case "SubscriptionTerminated" ->
                    saga.release(d.eventId(), codec.payload(d, SubscriptionTerminated.class).subscriptionId());
            default -> {
            }
        }
    }
}
