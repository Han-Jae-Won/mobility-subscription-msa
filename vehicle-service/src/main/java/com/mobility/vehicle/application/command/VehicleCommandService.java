package com.mobility.vehicle.application.command;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mobility.events.Topics;
import com.mobility.events.vehicle.VehicleEvents.VehicleAssigned;
import com.mobility.events.vehicle.VehicleEvents.VehicleAssignmentFailed;
import com.mobility.vehicle.application.port.in.ManageVehicleUseCase;
import com.mobility.vehicle.application.port.in.VehicleSagaUseCase;
import com.mobility.vehicle.application.port.out.AssignmentRequestStore;
import com.mobility.vehicle.application.port.out.EventOutbox;
import com.mobility.vehicle.application.port.out.ProcessedEventStore;
import com.mobility.vehicle.application.port.out.VehicleLock;
import com.mobility.vehicle.application.port.out.VehicleRepository;
import com.mobility.vehicle.domain.AssignmentRequest;
import com.mobility.vehicle.domain.Vehicle;
import com.mobility.vehicle.domain.VehicleStatus;

@Service
@Transactional
public class VehicleCommandService implements VehicleSagaUseCase, ManageVehicleUseCase {

    private static final Logger log = LoggerFactory.getLogger(VehicleCommandService.class);
    static final String CONSUMER = "vehicle-saga";

    private final VehicleRepository vehicles;
    private final AssignmentRequestStore requests;
    private final VehicleLock lock;
    private final EventOutbox outbox;
    private final ProcessedEventStore processedEvents;

    public VehicleCommandService(VehicleRepository vehicles, AssignmentRequestStore requests, VehicleLock lock,
                                 EventOutbox outbox, ProcessedEventStore processedEvents) {
        this.vehicles = vehicles;
        this.requests = requests;
        this.lock = lock;
        this.outbox = outbox;
        this.processedEvents = processedEvents;
    }

    @Override
    public void rememberRequest(String eventId, String subscriptionId, String grade) {
        if (processedEvents.markProcessed(CONSUMER, eventId)) {
            requests.save(new AssignmentRequest(subscriptionId, grade));
        }
    }

    /**
     * 결제 완료 후 같은 등급의 가용 차량을 하나 배정한다.
     * 후보마다 Redis 락을 잡아 동시 배정을 막고, 저장 시 @Version으로 한 번 더 막는다.
     * 가용 차량이 없으면 VehicleAssignmentFailed를 발행해 구독 취소와 환불(보상)을 일으킨다.
     */
    @Override
    public void assign(String eventId, String subscriptionId) {
        if (!processedEvents.markProcessed(CONSUMER, eventId)) {
            return;
        }
        AssignmentRequest request = requests.find(subscriptionId)
                // 구독 신청 이벤트가 아직 안 왔으면 예외로 재시도를 유도한다.
                .orElseThrow(() -> new IllegalStateException("배정 요청을 아직 받지 못했습니다: " + subscriptionId));
        String owner = UUID.randomUUID().toString();
        for (Vehicle candidate : vehicles.findAvailableByGrade(request.grade())) {
            if (!lock.tryLock(candidate.id(), owner)) {
                continue;
            }
            try {
                Vehicle vehicle = vehicles.findById(candidate.id()).orElseThrow();
                if (!vehicle.isAvailable()) {
                    continue;
                }
                vehicle.assignTo(subscriptionId);
                vehicles.save(vehicle);
                outbox.append(Topics.VEHICLE_EVENTS, subscriptionId, new VehicleAssigned(subscriptionId, vehicle.id()));
                log.info("assigned {} to {}", vehicle.plateNumber(), subscriptionId);
                return;
            } finally {
                lock.unlock(candidate.id(), owner);
            }
        }
        outbox.append(Topics.VEHICLE_EVENTS, subscriptionId,
                new VehicleAssignmentFailed(subscriptionId, request.grade() + " 등급 가용 차량 없음"));
    }

    @Override
    public void release(String eventId, String subscriptionId) {
        if (!processedEvents.markProcessed(CONSUMER, eventId)) {
            return;
        }
        vehicles.findBySubscriptionId(subscriptionId).ifPresent(vehicle -> {
            vehicle.release();
            vehicles.save(vehicle);
        });
    }

    @Override
    public Vehicle register(String plateNumber, String model, String grade) {
        Vehicle vehicle = Vehicle.register(plateNumber, model, grade);
        vehicles.save(vehicle);
        return vehicle;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Vehicle> vehicles(VehicleStatus status) {
        return vehicles.findAll(status);
    }
}
