package com.mobility.vehicle.application.port.in;

/** 차량 서비스의 Saga 참여: 신청 시 등급 기억, 결제 완료 시 배정, 해지 시 반납. */
public interface VehicleSagaUseCase {

    void rememberRequest(String eventId, String subscriptionId, String grade);

    void assign(String eventId, String subscriptionId);

    void release(String eventId, String subscriptionId);
}
