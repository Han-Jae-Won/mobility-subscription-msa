package com.mobility.payment;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.mobility.events.payment.PaymentEvents.PaymentCompleted;
import com.mobility.events.payment.PaymentEvents.PaymentFailed;
import com.mobility.events.payment.PaymentEvents.PaymentRefunded;
import com.mobility.payment.application.command.PaymentCommandService;
import com.mobility.payment.application.port.out.PaymentGateway;
import com.mobility.payment.application.port.out.PaymentRepository;
import com.mobility.payment.domain.Payment;
import com.mobility.payment.domain.PaymentStatus;

class PaymentCommandServiceTest {

    private final Map<String, Payment> store = new HashMap<>();
    private final List<Object> published = new ArrayList<>();
    private final Set<String> processed = new HashSet<>();

    private final PaymentRepository repository = new PaymentRepository() {
        public Optional<Payment> findBySubscriptionId(String id) { return Optional.ofNullable(store.get(id)); }
        public List<Payment> findAllBySubscriptionId(String id) { return findBySubscriptionId(id).stream().toList(); }
        public void save(Payment p) { store.put(p.subscriptionId(), p); }
    };
    private final PaymentGateway limit10m = (sid, amount) -> amount.compareTo(BigDecimal.valueOf(10_000_000)) > 0
            ? PaymentGateway.Result.declined("한도 초과") : PaymentGateway.Result.ok();

    private final PaymentCommandService service = new PaymentCommandService(repository, limit10m,
            (topic, key, event) -> published.add(event), (c, e) -> processed.add(c + e), Clock.systemUTC());

    @Test
    void 한도_이내면_승인하고_PaymentCompleted를_발행한다() {
        service.pay("e1", "sub-1", BigDecimal.valueOf(2_370_000));

        assertThat(store.get("sub-1").status()).isEqualTo(PaymentStatus.APPROVED);
        assertThat(published).singleElement().isInstanceOf(PaymentCompleted.class);
    }

    @Test
    void 한도를_넘으면_거절하고_PaymentFailed를_발행한다() {
        service.pay("e1", "sub-1", BigDecimal.valueOf(10_680_000));

        assertThat(store.get("sub-1").status()).isEqualTo(PaymentStatus.DECLINED);
        assertThat(published).singleElement().isInstanceOf(PaymentFailed.class);
    }

    @Test
    void 차량_배정_실패면_환불한다_중복_이벤트는_무시() {
        service.pay("e1", "sub-1", BigDecimal.valueOf(2_670_000));
        service.refund("e2", "sub-1");
        service.refund("e2", "sub-1");

        assertThat(store.get("sub-1").status()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(published).hasExactlyElementsOfTypes(PaymentCompleted.class, PaymentRefunded.class);
    }
}
