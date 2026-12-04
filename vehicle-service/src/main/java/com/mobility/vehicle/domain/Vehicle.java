package com.mobility.vehicle.domain;

import java.util.Objects;

/** 차량 애그리거트. 한 번에 한 구독에만 배정될 수 있다. */
public class Vehicle {

    private final String id;
    private final String plateNumber;
    private final String model;
    private final String grade;
    private VehicleStatus status;
    private String subscriptionId;
    private final Long version;

    private Vehicle(String id, String plateNumber, String model, String grade, VehicleStatus status,
                    String subscriptionId, Long version) {
        this.id = Objects.requireNonNull(id);
        this.plateNumber = Objects.requireNonNull(plateNumber);
        this.model = Objects.requireNonNull(model);
        this.grade = Objects.requireNonNull(grade);
        this.status = Objects.requireNonNull(status);
        this.subscriptionId = subscriptionId;
        this.version = version;
    }

    public static Vehicle register(String plateNumber, String model, String grade) {
        return new Vehicle(plateNumber, plateNumber, model, grade, VehicleStatus.AVAILABLE, null, null);
    }

    public static Vehicle reconstitute(String id, String plateNumber, String model, String grade, VehicleStatus status,
                                       String subscriptionId, Long version) {
        return new Vehicle(id, plateNumber, model, grade, status, subscriptionId, version);
    }

    public void assignTo(String subscriptionId) {
        if (status != VehicleStatus.AVAILABLE) {
            throw new IllegalStateException(plateNumber + " 차량은 이미 배정되어 있습니다");
        }
        this.status = VehicleStatus.ASSIGNED;
        this.subscriptionId = Objects.requireNonNull(subscriptionId);
    }

    /** 구독 해지 시 반납: 다시 배정 가능한 상태가 된다. */
    public void release() {
        if (status != VehicleStatus.ASSIGNED) {
            throw new IllegalStateException(plateNumber + " 차량은 배정 상태가 아닙니다");
        }
        this.status = VehicleStatus.AVAILABLE;
        this.subscriptionId = null;
    }

    public boolean isAvailable() {
        return status == VehicleStatus.AVAILABLE;
    }

    public String id() { return id; }
    public String plateNumber() { return plateNumber; }
    public String model() { return model; }
    public String grade() { return grade; }
    public VehicleStatus status() { return status; }
    public String subscriptionId() { return subscriptionId; }
    public Long version() { return version; }
}
