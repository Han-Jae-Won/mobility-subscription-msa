package com.mobility.subscription.domain;

public enum SubscriptionStatus {
    /** 신청됨, 결제 대기 */
    REQUESTED,
    /** 결제 완료, 차량 배정 대기 */
    PAID,
    /** 차량 배정 완료, 이용 중 */
    ACTIVE,
    /** 결제 실패나 배정 실패로 취소됨 (Saga 보상) */
    CANCELLED,
    /** 이용 중 해지됨 */
    TERMINATED
}
