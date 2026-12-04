package com.mobility.vehicle.adapter.in.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.mobility.vehicle.application.port.in.ManageVehicleUseCase;
import com.mobility.vehicle.domain.Vehicle;
import com.mobility.vehicle.domain.VehicleStatus;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@Tag(name = "차량")
@RestController
class VehicleController {

    private final ManageVehicleUseCase vehicles;

    VehicleController(ManageVehicleUseCase vehicles) {
        this.vehicles = vehicles;
    }

    record VehicleResponse(String vehicleId, String plateNumber, String model, String grade, String status,
                           String subscriptionId) {
        static VehicleResponse of(Vehicle v) {
            return new VehicleResponse(v.id(), v.plateNumber(), v.model(), v.grade(), v.status().name(),
                    v.subscriptionId());
        }
    }

    record RegisterRequest(@NotBlank String plateNumber, @NotBlank String model, @NotBlank String grade) {
    }

    @Operation(summary = "차량 목록 (status=AVAILABLE|ASSIGNED, 생략 시 전체)")
    @GetMapping("/api/vehicles")
    List<VehicleResponse> vehicles(@RequestParam(required = false) VehicleStatus status) {
        return vehicles.vehicles(status).stream().map(VehicleResponse::of).toList();
    }

    @Operation(summary = "차량 등록 (데모 데이터용)")
    @PostMapping("/api/vehicles")
    @ResponseStatus(HttpStatus.CREATED)
    VehicleResponse register(@Valid @RequestBody RegisterRequest request) {
        return VehicleResponse.of(vehicles.register(request.plateNumber(), request.model(), request.grade()));
    }
}
