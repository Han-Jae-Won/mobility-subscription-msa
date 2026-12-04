package com.mobility.events;

/** Kafka 토픽 이름. 메시지 키는 항상 subscriptionId. */
public final class Topics {
    public static final String SUBSCRIPTION_EVENTS = "subscription.events";
    public static final String PAYMENT_EVENTS = "payment.events";
    public static final String VEHICLE_EVENTS = "vehicle.events";

    private Topics() {
    }
}
