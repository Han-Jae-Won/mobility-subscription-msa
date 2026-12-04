package com.mobility.subscription.application.port.in;

import com.mobility.events.payment.PaymentEvents.PaymentRefunded;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionActivated;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionCancelled;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionPaymentConfirmed;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionRequested;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionTerminated;

/** 통합 이벤트를 받아 조회 모델을 갱신한다. */
public interface SubscriptionProjectionUseCase {

    void on(String eventId, SubscriptionRequested event);

    void on(String eventId, SubscriptionPaymentConfirmed event);

    void on(String eventId, SubscriptionActivated event);

    void on(String eventId, SubscriptionCancelled event);

    void on(String eventId, SubscriptionTerminated event);

    void on(String eventId, PaymentRefunded event);
}
