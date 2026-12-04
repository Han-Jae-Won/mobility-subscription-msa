package com.mobility.payment.application.command;

import java.math.BigDecimal;
import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mobility.events.Topics;
import com.mobility.events.payment.PaymentEvents.PaymentCompleted;
import com.mobility.events.payment.PaymentEvents.PaymentFailed;
import com.mobility.events.payment.PaymentEvents.PaymentRefunded;
import com.mobility.payment.application.port.in.PaymentSagaUseCase;
import com.mobility.payment.application.port.out.EventOutbox;
import com.mobility.payment.application.port.out.PaymentGateway;
import com.mobility.payment.application.port.out.PaymentRepository;
import com.mobility.payment.application.port.out.ProcessedEventStore;
import com.mobility.payment.domain.Payment;

@Service
@Transactional
public class PaymentCommandService implements PaymentSagaUseCase {

    static final String CONSUMER = "payment-saga";

    private final PaymentRepository payments;
    private final PaymentGateway gateway;
    private final EventOutbox outbox;
    private final ProcessedEventStore processedEvents;
    private final Clock clock;

    public PaymentCommandService(PaymentRepository payments, PaymentGateway gateway, EventOutbox outbox,
                                 ProcessedEventStore processedEvents, Clock clock) {
        this.payments = payments;
        this.gateway = gateway;
        this.outbox = outbox;
        this.processedEvents = processedEvents;
        this.clock = clock;
    }

    @Override
    public void pay(String eventId, String subscriptionId, BigDecimal amount) {
        if (!processedEvents.markProcessed(CONSUMER, eventId) || payments.findBySubscriptionId(subscriptionId).isPresent()) {
            return;
        }
        PaymentGateway.Result result = gateway.approve(subscriptionId, amount);
        if (result.approved()) {
            Payment payment = Payment.approved(subscriptionId, amount, clock.instant());
            payments.save(payment);
            outbox.append(Topics.PAYMENT_EVENTS, subscriptionId,
                    new PaymentCompleted(subscriptionId, payment.id(), amount));
        } else {
            payments.save(Payment.declined(subscriptionId, amount, result.reason()));
            outbox.append(Topics.PAYMENT_EVENTS, subscriptionId, new PaymentFailed(subscriptionId, result.reason()));
        }
    }

    @Override
    public void refund(String eventId, String subscriptionId) {
        if (!processedEvents.markProcessed(CONSUMER, eventId)) {
            return;
        }
        payments.findBySubscriptionId(subscriptionId).ifPresent(payment -> {
            payment.refund(clock.instant());
            payments.save(payment);
            outbox.append(Topics.PAYMENT_EVENTS, subscriptionId, new PaymentRefunded(subscriptionId, payment.id()));
        });
    }
}
