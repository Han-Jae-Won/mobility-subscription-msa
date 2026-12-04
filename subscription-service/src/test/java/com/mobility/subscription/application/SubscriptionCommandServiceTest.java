package com.mobility.subscription.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.mobility.subscription.application.command.SubscriptionCommandService;
import com.mobility.subscription.application.port.in.RequestSubscriptionUseCase.Command;
import com.mobility.subscription.application.port.out.EventOutbox;
import com.mobility.subscription.application.port.out.PlanRepository;
import com.mobility.subscription.application.port.out.ProcessedEventStore;
import com.mobility.subscription.application.port.out.SubscriptionRepository;
import com.mobility.subscription.domain.Money;
import com.mobility.subscription.domain.Plan;
import com.mobility.subscription.domain.PlanId;
import com.mobility.subscription.domain.Subscription;
import com.mobility.subscription.domain.SubscriptionId;
import com.mobility.subscription.domain.SubscriptionStatus;
import com.mobility.subscription.domain.event.SubscriptionDomainEvent;
import com.mobility.subscription.domain.event.SubscriptionPaymentConfirmed;
import com.mobility.subscription.domain.event.SubscriptionRequested;

/** 포트를 메모리 가짜로 바꿔 유스케이스만 검증한다. MongoDB, Kafka 없이 돈다 (헥사고날의 이점). */
class SubscriptionCommandServiceTest {

    private final Map<SubscriptionId, Subscription> store = new HashMap<>();
    private final List<SubscriptionDomainEvent> outbox = new ArrayList<>();
    private final Set<String> processed = new HashSet<>();

    private final SubscriptionRepository repository = new SubscriptionRepository() {
        public Optional<Subscription> findById(SubscriptionId id) { return Optional.ofNullable(store.get(id)); }
        public void save(Subscription s) { store.put(s.id(), s); }
    };
    private final PlanRepository plans = new PlanRepository() {
        final Plan ev = new Plan(new PlanId("PLAN-EV"), "전기차 월 구독", "EV", Money.won(790_000), 3);
        public List<Plan> findAll() { return List.of(ev); }
        public Optional<Plan> findById(PlanId id) { return id.equals(ev.id()) ? Optional.of(ev) : Optional.empty(); }
    };
    private final EventOutbox eventOutbox = outbox::addAll;
    private final ProcessedEventStore processedEvents = (consumer, eventId) -> processed.add(consumer + eventId);

    private final SubscriptionCommandService service =
            new SubscriptionCommandService(repository, plans, eventOutbox, processedEvents, Clock.systemUTC());

    @Test
    void 신청하면_저장되고_Outbox에_신청_이벤트가_기록된다() {
        SubscriptionId id = service.request(new Command("member-1", "PLAN-EV", 3));

        assertThat(store.get(id).status()).isEqualTo(SubscriptionStatus.REQUESTED);
        assertThat(outbox).singleElement().isInstanceOf(SubscriptionRequested.class);
    }

    @Test
    void 같은_결제_이벤트를_두_번_받아도_한_번만_처리한다() {
        SubscriptionId id = service.request(new Command("member-1", "PLAN-EV", 3));
        outbox.clear();

        service.onPaymentCompleted("evt-1", id.value(), "pay-1");
        service.onPaymentCompleted("evt-1", id.value(), "pay-1");

        assertThat(store.get(id).status()).isEqualTo(SubscriptionStatus.PAID);
        assertThat(outbox).singleElement().isInstanceOf(SubscriptionPaymentConfirmed.class);
    }
}
