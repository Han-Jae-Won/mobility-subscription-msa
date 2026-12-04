package com.mobility.subscription.domain;

import java.math.BigDecimal;
import java.util.Objects;

/** 금액 값 객체. 데모에서는 원화(KRW)만 다룬다. */
public record Money(BigDecimal amount) {

    public static final Money ZERO = new Money(BigDecimal.ZERO);

    public Money {
        Objects.requireNonNull(amount, "amount");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("금액은 음수일 수 없습니다");
        }
    }

    public static Money won(long amount) {
        return new Money(BigDecimal.valueOf(amount));
    }

    public Money times(int multiplier) {
        return new Money(amount.multiply(BigDecimal.valueOf(multiplier)));
    }
}
