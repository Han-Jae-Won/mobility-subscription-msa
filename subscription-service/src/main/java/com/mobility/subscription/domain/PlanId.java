package com.mobility.subscription.domain;

public record PlanId(String value) {
    public PlanId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("planId는 비어 있을 수 없습니다");
        }
    }
}
