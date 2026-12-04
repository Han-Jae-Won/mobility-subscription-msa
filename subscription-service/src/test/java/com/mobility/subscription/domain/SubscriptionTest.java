package com.mobility.subscription.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.mobility.subscription.domain.event.SubscriptionActivated;
import com.mobility.subscription.domain.event.SubscriptionCancelled;
import com.mobility.subscription.domain.event.SubscriptionPaymentConfirmed;
import com.mobility.subscription.domain.event.SubscriptionRequested;
import com.mobility.subscription.domain.event.SubscriptionTerminated;

/** 스프링 없이 도는 순수 도메인 테스트. */
class SubscriptionTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-04T00:00:00Z"), ZoneId.of("Asia/Seoul"));
    private final Plan suv = new Plan(new PlanId("PLAN-SUV"), "중형 SUV 월 구독", "SUV", Money.won(890_000), 3);
    private final MemberId member = new MemberId("member-1");

    @Test
    @DisplayName("구독 신청: REQUESTED 상태가 되고 총액과 신청 이벤트가 생긴다")
    void request() {
        Subscription s = Subscription.request(member, suv, 6, clock);

        assertThat(s.status()).isEqualTo(SubscriptionStatus.REQUESTED);
        assertThat(s.totalAmount()).isEqualTo(Money.won(5_340_000));
        assertThat(s.pendingEvents()).singleElement().isInstanceOf(SubscriptionRequested.class);
    }

    @Test
    @DisplayName("플랜의 최소 기간보다 짧으면 신청할 수 없다")
    void requestShorterThanMinimum() {
        assertThatThrownBy(() -> Subscription.request(member, suv, 2, clock))
                .isInstanceOf(SubscriptionException.class)
                .hasMessageContaining("최소 3개월");
    }

    @Test
    @DisplayName("정상 흐름: 결제 확인 → 차량 배정 → 해지")
    void happyPath() {
        Subscription s = Subscription.request(member, suv, 3, clock);
        s.pullEvents();

        s.confirmPayment("pay-1", clock);
        s.activate("car-1", clock);

        assertThat(s.status()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(s.period().startDate()).isEqualTo(LocalDate.of(2026, 12, 4));
        assertThat(s.period().endDate()).isEqualTo(LocalDate.of(2027, 3, 4));

        s.terminate(member, clock);
        assertThat(s.status()).isEqualTo(SubscriptionStatus.TERMINATED);
        assertThat(s.pullEvents()).hasExactlyElementsOfTypes(
                SubscriptionPaymentConfirmed.class, SubscriptionActivated.class, SubscriptionTerminated.class);
        assertThat(s.pendingEvents()).isEmpty();
    }

    @Test
    @DisplayName("보상: 결제가 실패하면 CANCELLED가 되고 사유가 남는다")
    void paymentFailure() {
        Subscription s = Subscription.request(member, suv, 3, clock);

        s.cancelByPaymentFailure("한도 초과", clock);

        assertThat(s.status()).isEqualTo(SubscriptionStatus.CANCELLED);
        assertThat(s.cancelReason()).contains("한도 초과");
        assertThat(s.pendingEvents()).last().isInstanceOf(SubscriptionCancelled.class);
    }

    @Test
    @DisplayName("보상: 결제 후 차량이 없으면 CANCELLED가 된다")
    void vehicleShortage() {
        Subscription s = Subscription.request(member, suv, 3, clock);
        s.confirmPayment("pay-1", clock);

        s.cancelByVehicleShortage("SUV 재고 없음", clock);

        assertThat(s.status()).isEqualTo(SubscriptionStatus.CANCELLED);
    }

    @Test
    @DisplayName("결제 전에는 이용을 시작할 수 없다")
    void cannotActivateBeforePayment() {
        Subscription s = Subscription.request(member, suv, 3, clock);

        assertThatThrownBy(() -> s.activate("car-1", clock)).isInstanceOf(SubscriptionException.class);
    }

    @Test
    @DisplayName("다른 회원은 해지할 수 없다")
    void onlyOwnerCanTerminate() {
        Subscription s = Subscription.request(member, suv, 3, clock);
        s.confirmPayment("pay-1", clock);
        s.activate("car-1", clock);

        assertThatThrownBy(() -> s.terminate(new MemberId("someone-else"), clock))
                .isInstanceOf(SubscriptionException.class);
    }
}
