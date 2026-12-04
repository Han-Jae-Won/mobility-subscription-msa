package com.mobility.subscription.domain;

import java.time.LocalDate;

/** 이용 기간 값 객체. 차량 배정 시점부터 개월 수만큼. */
public record SubscriptionPeriod(LocalDate startDate, LocalDate endDate) {

    public SubscriptionPeriod {
        if (!endDate.isAfter(startDate)) {
            throw new IllegalArgumentException("종료일은 시작일보다 뒤여야 합니다");
        }
    }

    public static SubscriptionPeriod startingAt(LocalDate start, int months) {
        return new SubscriptionPeriod(start, start.plusMonths(months));
    }
}
