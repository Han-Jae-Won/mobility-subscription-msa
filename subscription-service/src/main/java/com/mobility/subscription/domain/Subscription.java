package com.mobility.subscription.domain;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.mobility.subscription.domain.event.SubscriptionActivated;
import com.mobility.subscription.domain.event.SubscriptionCancelled;
import com.mobility.subscription.domain.event.SubscriptionDomainEvent;
import com.mobility.subscription.domain.event.SubscriptionPaymentConfirmed;
import com.mobility.subscription.domain.event.SubscriptionRequested;
import com.mobility.subscription.domain.event.SubscriptionTerminated;

/**
 * 구독 애그리거트 루트.
 *
 * <pre>
 * REQUESTED --결제 완료--> PAID --차량 배정--> ACTIVE --해지--> TERMINATED
 *     \--결제 실패--> CANCELLED    \--배정 실패--> CANCELLED
 * </pre>
 *
 * 상태 변경은 모두 이 클래스의 메서드를 거치고, 변경마다 도메인 이벤트가 쌓인다.
 * 쌓인 이벤트는 저장 시 Outbox로 옮겨져 Kafka로 발행된다.
 */
public class Subscription {

    private final SubscriptionId id;
    private final MemberId memberId;
    private final PlanId planId;
    private final String planName;
    private final Money monthlyFee;
    private final int months;
    private final Instant requestedAt;
    private SubscriptionStatus status;
    private String paymentId;
    private String vehicleId;
    private SubscriptionPeriod period;
    private String cancelReason;
    private final Long version;

    private final List<SubscriptionDomainEvent> events = new ArrayList<>();

    private Subscription(SubscriptionId id, MemberId memberId, PlanId planId, String planName, Money monthlyFee,
                         int months, Instant requestedAt, SubscriptionStatus status, String paymentId,
                         String vehicleId, SubscriptionPeriod period, String cancelReason, Long version) {
        this.id = Objects.requireNonNull(id);
        this.memberId = Objects.requireNonNull(memberId);
        this.planId = Objects.requireNonNull(planId);
        this.planName = planName;
        this.monthlyFee = Objects.requireNonNull(monthlyFee);
        this.months = months;
        this.requestedAt = requestedAt;
        this.status = Objects.requireNonNull(status);
        this.paymentId = paymentId;
        this.vehicleId = vehicleId;
        this.period = period;
        this.cancelReason = cancelReason;
        this.version = version;
    }

    /** 구독 신청. 플랜의 최소 기간보다 짧으면 거절한다. */
    public static Subscription request(MemberId memberId, Plan plan, int months, Clock clock) {
        if (months < plan.minMonths()) {
            throw new SubscriptionException(
                    "%s 플랜은 최소 %d개월 이상 구독해야 합니다".formatted(plan.name(), plan.minMonths()));
        }
        if (months > 36) {
            throw new SubscriptionException("구독 기간은 최대 36개월입니다");
        }
        Instant now = clock.instant();
        Subscription s = new Subscription(SubscriptionId.newId(), memberId, plan.id(), plan.name(),
                plan.monthlyFee(), months, now, SubscriptionStatus.REQUESTED, null, null, null, null, null);
        s.events.add(new SubscriptionRequested(s.id, memberId, plan, months, s.totalAmount(), now));
        return s;
    }

    /** 저장소에서 다시 만들 때만 쓴다. 이벤트는 쌓이지 않는다. */
    public static Subscription reconstitute(SubscriptionId id, MemberId memberId, PlanId planId, String planName,
                                            Money monthlyFee, int months, Instant requestedAt,
                                            SubscriptionStatus status, String paymentId, String vehicleId,
                                            SubscriptionPeriod period, String cancelReason, Long version) {
        return new Subscription(id, memberId, planId, planName, monthlyFee, months, requestedAt, status,
                paymentId, vehicleId, period, cancelReason, version);
    }

    /** 결제 완료 이벤트에 반응: REQUESTED → PAID */
    public void confirmPayment(String paymentId, Clock clock) {
        requireStatus(SubscriptionStatus.REQUESTED, "결제 확인");
        this.status = SubscriptionStatus.PAID;
        this.paymentId = paymentId;
        events.add(new SubscriptionPaymentConfirmed(id, paymentId, clock.instant()));
    }

    /** 결제 실패 이벤트에 반응 (보상): REQUESTED → CANCELLED */
    public void cancelByPaymentFailure(String reason, Clock clock) {
        requireStatus(SubscriptionStatus.REQUESTED, "결제 실패 취소");
        cancel("결제 실패: " + reason, clock);
    }

    /** 차량 배정 이벤트에 반응: PAID → ACTIVE. 배정일부터 이용 기간이 시작된다. */
    public void activate(String vehicleId, Clock clock) {
        requireStatus(SubscriptionStatus.PAID, "이용 시작");
        this.status = SubscriptionStatus.ACTIVE;
        this.vehicleId = Objects.requireNonNull(vehicleId);
        this.period = SubscriptionPeriod.startingAt(LocalDate.now(clock), months);
        events.add(new SubscriptionActivated(id, vehicleId, period, clock.instant()));
    }

    /** 차량 배정 실패 이벤트에 반응 (보상): PAID → CANCELLED. 환불은 결제 서비스가 같은 이벤트로 처리한다. */
    public void cancelByVehicleShortage(String reason, Clock clock) {
        requireStatus(SubscriptionStatus.PAID, "배정 실패 취소");
        cancel("차량 배정 실패: " + reason, clock);
    }

    /** 회원의 해지 요청: ACTIVE → TERMINATED */
    public void terminate(MemberId requester, Clock clock) {
        if (!memberId.equals(requester)) {
            throw new SubscriptionException("본인의 구독만 해지할 수 있습니다");
        }
        requireStatus(SubscriptionStatus.ACTIVE, "해지");
        this.status = SubscriptionStatus.TERMINATED;
        events.add(new SubscriptionTerminated(id, vehicleId, clock.instant()));
    }

    public Money totalAmount() {
        return monthlyFee.times(months);
    }

    /** 쌓인 이벤트를 꺼내고 비운다. 저장 어댑터가 Outbox에 옮길 때 호출한다. */
    public List<SubscriptionDomainEvent> pullEvents() {
        List<SubscriptionDomainEvent> pulled = List.copyOf(events);
        events.clear();
        return pulled;
    }

    public List<SubscriptionDomainEvent> pendingEvents() {
        return Collections.unmodifiableList(events);
    }

    private void cancel(String reason, Clock clock) {
        this.status = SubscriptionStatus.CANCELLED;
        this.cancelReason = reason;
        events.add(new SubscriptionCancelled(id, reason, clock.instant()));
    }

    private void requireStatus(SubscriptionStatus expected, String action) {
        if (status != expected) {
            throw new SubscriptionException(
                    "%s 상태에서는 %s을(를) 할 수 없습니다 (필요한 상태: %s)".formatted(status, action, expected));
        }
    }

    public SubscriptionId id() { return id; }
    public MemberId memberId() { return memberId; }
    public PlanId planId() { return planId; }
    public String planName() { return planName; }
    public Money monthlyFee() { return monthlyFee; }
    public int months() { return months; }
    public Instant requestedAt() { return requestedAt; }
    public SubscriptionStatus status() { return status; }
    public String paymentId() { return paymentId; }
    public String vehicleId() { return vehicleId; }
    public SubscriptionPeriod period() { return period; }
    public String cancelReason() { return cancelReason; }
    public Long version() { return version; }
}
