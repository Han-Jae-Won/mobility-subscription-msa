package com.mobility.events.vehicle;

/** 차량 서비스가 vehicle.events 토픽에 발행하는 통합 이벤트. */
public final class VehicleEvents {

    private VehicleEvents() {
    }

    public record VehicleAssigned(String subscriptionId, String vehicleId) {
    }

    public record VehicleAssignmentFailed(String subscriptionId, String reason) {
    }
}
