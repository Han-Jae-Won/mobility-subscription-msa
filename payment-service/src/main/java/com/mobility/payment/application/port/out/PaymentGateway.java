package com.mobility.payment.application.port.out;

import java.math.BigDecimal;

/** 외부 PG 포트. 데모에서는 가짜 PG 어댑터가 구현한다. */
public interface PaymentGateway {

    Result approve(String subscriptionId, BigDecimal amount);

    record Result(boolean approved, String reason) {
        public static Result ok() {
            return new Result(true, null);
        }

        public static Result declined(String reason) {
            return new Result(false, reason);
        }
    }
}
