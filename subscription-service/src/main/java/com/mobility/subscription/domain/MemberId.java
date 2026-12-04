package com.mobility.subscription.domain;

public record MemberId(String value) {
    public MemberId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("memberId는 비어 있을 수 없습니다");
        }
    }
}
