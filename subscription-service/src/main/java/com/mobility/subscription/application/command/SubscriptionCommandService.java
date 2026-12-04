package com.mobility.subscription.application.command;

import java.time.Clock;
import java.util.function.Consumer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mobility.subscription.application.port.in.RequestSubscriptionUseCase;
import com.mobility.subscription.application.port.in.SubscriptionSagaUseCase;
import com.mobility.subscription.application.port.in.TerminateSubscriptionUseCase;
import com.mobility.subscription.application.port.out.EventOutbox;
import com.mobility.subscription.application.port.out.PlanRepository;
import com.mobility.subscription.application.port.out.ProcessedEventStore;
import com.mobility.subscription.application.port.out.SubscriptionRepository;
import com.mobility.subscription.domain.MemberId;
import com.mobility.subscription.domain.Plan;
import com.mobility.subscription.domain.PlanId;
import com.mobility.subscription.domain.Subscription;
import com.mobility.subscription.domain.SubscriptionId;

/**
 * 구독 Command 유스케이스.
 * 모든 메서드는 "애그리거트 로드 → 도메인 메서드 호출 → 저장 + Outbox 기록"을 한 트랜잭션으로 처리한다.
 */
@Service
@Transactional
public class SubscriptionCommandService
        implements RequestSubscriptionUseCase, TerminateSubscriptionUseCase, SubscriptionSagaUseCase {

    static final String SAGA_CONSUMER = "subscription-saga";

    private final SubscriptionRepository subscriptions;
    private final PlanRepository plans;
    private final EventOutbox outbox;
    private final ProcessedEventStore processedEvents;
    private final Clock clock;

    public SubscriptionCommandService(SubscriptionRepository subscriptions, PlanRepository plans, EventOutbox outbox,
                                      ProcessedEventStore processedEvents, Clock clock) {
        this.subscriptions = subscriptions;
        this.plans = plans;
        this.outbox = outbox;
        this.processedEvents = processedEvents;
        this.clock = clock;
    }

    @Override
    public SubscriptionId request(Command command) {
        Plan plan = plans.findById(new PlanId(command.planId()))
                .orElseThrow(() -> new NotFoundException("플랜을 찾을 수 없습니다: " + command.planId()));
        Subscription subscription = Subscription.request(new MemberId(command.memberId()), plan, command.months(), clock);
        store(subscription);
        return subscription.id();
    }

    @Override
    public void terminate(String subscriptionId, String memberId) {
        Subscription subscription = load(subscriptionId);
        subscription.terminate(new MemberId(memberId), clock);
        store(subscription);
    }

    @Override
    public void onPaymentCompleted(String eventId, String subscriptionId, String paymentId) {
        react(eventId, subscriptionId, s -> s.confirmPayment(paymentId, clock));
    }

    @Override
    public void onPaymentFailed(String eventId, String subscriptionId, String reason) {
        react(eventId, subscriptionId, s -> s.cancelByPaymentFailure(reason, clock));
    }

    @Override
    public void onVehicleAssigned(String eventId, String subscriptionId, String vehicleId) {
        react(eventId, subscriptionId, s -> s.activate(vehicleId, clock));
    }

    @Override
    public void onVehicleAssignmentFailed(String eventId, String subscriptionId, String reason) {
        react(eventId, subscriptionId, s -> s.cancelByVehicleShortage(reason, clock));
    }

    /** 같은 이벤트를 두 번 받으면 두 번째는 무시한다 (Kafka at-least-once 대비). */
    private void react(String eventId, String subscriptionId, Consumer<Subscription> action) {
        if (!processedEvents.markProcessed(SAGA_CONSUMER, eventId)) {
            return;
        }
        Subscription subscription = load(subscriptionId);
        action.accept(subscription);
        store(subscription);
    }

    private Subscription load(String subscriptionId) {
        return subscriptions.findById(new SubscriptionId(subscriptionId))
                .orElseThrow(() -> new NotFoundException("구독을 찾을 수 없습니다: " + subscriptionId));
    }

    private void store(Subscription subscription) {
        var events = subscription.pullEvents();
        subscriptions.save(subscription);
        outbox.append(events);
    }
}
