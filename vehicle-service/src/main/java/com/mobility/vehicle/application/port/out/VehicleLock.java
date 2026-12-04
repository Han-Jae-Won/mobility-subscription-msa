package com.mobility.vehicle.application.port.out;

/** 같은 차량을 두 구독에 동시에 배정하지 않도록 거는 분산 락 (Redis 구현). */
public interface VehicleLock {

    boolean tryLock(String vehicleId, String owner);

    void unlock(String vehicleId, String owner);
}
