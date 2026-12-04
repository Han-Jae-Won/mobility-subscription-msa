package com.mobility.subscription.adapter.in.web;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.mobility.subscription.application.port.in.GetPlansQuery;
import com.mobility.subscription.application.port.in.GetSubscriptionQuery;
import com.mobility.subscription.application.port.in.RequestSubscriptionUseCase;
import com.mobility.subscription.application.port.in.TerminateSubscriptionUseCase;
import com.mobility.subscription.application.query.SubscriptionView;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Tag(name = "구독")
@RestController
class SubscriptionController {

    static final String MEMBER_HEADER = "X-Member-Id";

    private final RequestSubscriptionUseCase requestSubscription;
    private final TerminateSubscriptionUseCase terminateSubscription;
    private final GetSubscriptionQuery subscriptionQuery;
    private final GetPlansQuery plansQuery;

    SubscriptionController(RequestSubscriptionUseCase requestSubscription,
                           TerminateSubscriptionUseCase terminateSubscription,
                           GetSubscriptionQuery subscriptionQuery, GetPlansQuery plansQuery) {
        this.requestSubscription = requestSubscription;
        this.terminateSubscription = terminateSubscription;
        this.subscriptionQuery = subscriptionQuery;
        this.plansQuery = plansQuery;
    }

    record PlanResponse(String planId, String name, String vehicleGrade, BigDecimal monthlyFee, int minMonths) {
    }

    record SubscribeRequest(@NotBlank String planId, @Min(1) @Max(36) int months) {
    }

    @Operation(summary = "구독 플랜 목록")
    @GetMapping("/api/plans")
    List<PlanResponse> plans() {
        return plansQuery.plans().stream()
                .map(p -> new PlanResponse(p.id().value(), p.name(), p.vehicleGrade(), p.monthlyFee().amount(),
                        p.minMonths()))
                .toList();
    }

    @Operation(summary = "구독 신청", description = "결제와 차량 배정은 비동기로 진행된다. 202와 구독 ID를 돌려준다.")
    @PostMapping("/api/subscriptions")
    ResponseEntity<Map<String, String>> subscribe(@RequestHeader(MEMBER_HEADER) String memberId,
                                                  @Valid @RequestBody SubscribeRequest request) {
        var id = requestSubscription.request(
                new RequestSubscriptionUseCase.Command(memberId, request.planId(), request.months())).value();
        return ResponseEntity.accepted()
                .location(URI.create("/api/subscriptions/" + id))
                .body(Map.of("subscriptionId", id, "status", "REQUESTED"));
    }

    @Operation(summary = "구독 상세 (조회 모델, Redis 캐시)")
    @GetMapping("/api/subscriptions/{id}")
    ResponseEntity<SubscriptionView> subscription(@PathVariable String id) {
        return subscriptionQuery.findById(id)
                .map(r -> ResponseEntity.ok().header("X-Cache", r.fromCache() ? "HIT" : "MISS").body(r.view()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Operation(summary = "내 구독 목록")
    @GetMapping("/api/subscriptions/me")
    List<SubscriptionView> mySubscriptions(@RequestHeader(MEMBER_HEADER) String memberId) {
        return subscriptionQuery.findByMember(memberId);
    }

    @Operation(summary = "구독 해지")
    @PostMapping("/api/subscriptions/{id}/terminate")
    ResponseEntity<Void> terminate(@RequestHeader(MEMBER_HEADER) String memberId, @PathVariable String id) {
        terminateSubscription.terminate(id, memberId);
        return ResponseEntity.accepted().build();
    }
}
