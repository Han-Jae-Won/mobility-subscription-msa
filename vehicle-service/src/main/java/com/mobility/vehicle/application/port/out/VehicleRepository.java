package com.mobility.vehicle.application.port.out;

import java.util.List;
import java.util.Optional;

import com.mobility.vehicle.domain.Vehicle;
import com.mobility.vehicle.domain.VehicleStatus;

public interface VehicleRepository {

    Optional<Vehicle> findById(String id);

    Optional<Vehicle> findBySubscriptionId(String subscriptionId);

    List<Vehicle> findAvailableByGrade(String grade);

    List<Vehicle> findAll(VehicleStatus status);

    /** 낙관적 락(@Version). 다른 트랜잭션이 먼저 바꿨으면 실패한다. */
    void save(Vehicle vehicle);
}
