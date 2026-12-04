package com.mobility.subscription.application.query;

import java.time.Clock;
import java.util.function.UnaryOperator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mobility.events.payment.PaymentEvents.PaymentRefunded;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionActivated;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionCancelled;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionPaymentConfirmed;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionRequested;
import com.mobility.events.subscription.SubscriptionEvents.SubscriptionTerminated;
import com.mobility.subscription.application.port.in.SubscriptionProjectionUseCase;
import com.mobility.subscription.application.port.out.ProcessedEventStore;
import com.mobility.subscription.application.port.out.SubscriptionViewCache;
import com.mobility.subscription.application.port.out.SubscriptionViewStore;

/** 이벤트로 조회 모델을 만들고 고친다. 고칠 때마다 캐시를 비워 다음 조회가 새 값을 읽게 한다. */
@Service
@Transactional
public class SubscriptionProjector implements SubscriptionProjectionUseCase {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionProjector.class);
    static final String CONSUMER = "subscription-projection";

    private final SubscriptionViewStore store;
    private final SubscriptionViewCache cache;
    private final ProcessedEventStore processedEvents;
    private final Clock clock;

    public SubscriptionProjector(SubscriptionViewStore store, SubscriptionViewCache cache,
                                 ProcessedEventStore processedEvents, Clock clock) {
        this.store = store;
        this.cache = cache;
        this.processedEvents = processedEvents;
        this.clock = clock;
    }

    @Override
    public void on(String eventId, SubscriptionRequested e) {
        if (!processedEvents.markProcessed(CONSUMER, eventId)) {
            return;
        }
        store.save(new SubscriptionView(e.subscriptionId(), e.memberId(), e.planId(), e.planName(), e.vehicleGrade(),
                e.monthlyFee(), e.months(), e.totalAmount(), "REQUESTED", null, false, null, null, null, null,
                clock.instant()));
    }

    @Override
    public void on(String eventId, SubscriptionPaymentConfirmed e) {
        update(eventId, e.subscriptionId(), v -> v.paid(e.paymentId(), clock.instant()));
    }

    @Override
    public void on(String eventId, SubscriptionActivated e) {
        update(eventId, e.subscriptionId(), v -> v.activated(e.vehicleId(), e.startDate(), e.endDate(), clock.instant()));
    }

    @Override
    public void on(String eventId, SubscriptionCancelled e) {
        update(eventId, e.subscriptionId(), v -> v.cancelled(e.reason(), clock.instant()));
    }

    @Override
    public void on(String eventId, SubscriptionTerminated e) {
        update(eventId, e.subscriptionId(), v -> v.terminated(clock.instant()));
    }

    @Override
    public void on(String eventId, PaymentRefunded e) {
        update(eventId, e.subscriptionId(), v -> v.refunded(clock.instant()));
    }

    private void update(String eventId, String subscriptionId, UnaryOperator<SubscriptionView> change) {
        if (!processedEvents.markProcessed(CONSUMER, eventId)) {
            return;
        }
        // 같은 키로 파티셔닝하므로 한 구독의 이벤트는 순서대로 온다. 뷰가 없으면 재시도로 넘긴다.
        SubscriptionView view = store.findById(subscriptionId)
                .orElseThrow(() -> new IllegalStateException("조회 모델이 아직 없습니다: " + subscriptionId));
        store.save(change.apply(view));
        cache.evict(subscriptionId);
        log.debug("projection updated {}", subscriptionId);
    }
}
