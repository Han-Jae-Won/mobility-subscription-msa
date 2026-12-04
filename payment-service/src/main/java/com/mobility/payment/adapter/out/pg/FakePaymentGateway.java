package com.mobility.payment.adapter.out.pg;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.mobility.payment.application.port.out.PaymentGateway;

/**
 * 가짜 PG. 1회 결제 한도(기본 1,000만 원)를 넘으면 거절한다.
 * 예: 중형 SUV(월 89만 원) 12개월 = 1,068만 원 → 결제 실패 시나리오.
 */
@Component
class FakePaymentGateway implements PaymentGateway {

    private final BigDecimal limit;

    FakePaymentGateway(@Value("${payment.fake-pg.limit:10000000}") BigDecimal limit) {
        this.limit = limit;
    }

    @Override
    public Result approve(String subscriptionId, BigDecimal amount) {
        if (amount.compareTo(limit) > 0) {
            return Result.declined("카드 한도 초과 (한도 %,d원)".formatted(limit.longValue()));
        }
        return Result.ok();
    }
}
