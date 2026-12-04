package com.mobility.payment.application.port.in;

import java.math.BigDecimal;

/** 결제 서비스의 Saga 참여: 구독 신청 시 결제, 차량 배정 실패 시 환불(보상). */
public interface PaymentSagaUseCase {

    void pay(String eventId, String subscriptionId, BigDecimal amount);

    void refund(String eventId, String subscriptionId);
}
