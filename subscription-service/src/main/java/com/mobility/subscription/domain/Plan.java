package com.mobility.subscription.domain;

import java.util.Objects;

/** 구독 플랜. 구독 컨텍스트 안의 참조 데이터. */
public record Plan(PlanId id, String name, String vehicleGrade, Money monthlyFee, int minMonths) {

    public Plan {
        Objects.requireNonNull(id);
        Objects.requireNonNull(name);
        Objects.requireNonNull(vehicleGrade);
        Objects.requireNonNull(monthlyFee);
        if (minMonths < 1) {
            throw new IllegalArgumentException("최소 구독 기간은 1개월 이상이어야 합니다");
        }
    }
}
