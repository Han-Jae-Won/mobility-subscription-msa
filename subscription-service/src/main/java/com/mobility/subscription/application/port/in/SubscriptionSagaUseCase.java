package com.mobility.subscription.application.port.in;

/**
 * 다른 서비스의 이벤트에 반응하는 Saga 참여자 유스케이스.
 * eventId로 중복 수신을 걸러낸다(멱등).
 */
public interface SubscriptionSagaUseCase {

    void onPaymentCompleted(String eventId, String subscriptionId, String paymentId);

    void onPaymentFailed(String eventId, String subscriptionId, String reason);

    void onVehicleAssigned(String eventId, String subscriptionId, String vehicleId);

    void onVehicleAssignmentFailed(String eventId, String subscriptionId, String reason);
}
