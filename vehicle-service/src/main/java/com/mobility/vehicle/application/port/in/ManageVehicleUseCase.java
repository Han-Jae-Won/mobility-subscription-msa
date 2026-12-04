package com.mobility.vehicle.application.port.in;

import java.util.List;

import com.mobility.vehicle.domain.Vehicle;
import com.mobility.vehicle.domain.VehicleStatus;

public interface ManageVehicleUseCase {

    Vehicle register(String plateNumber, String model, String grade);

    List<Vehicle> vehicles(VehicleStatus status);
}
