package com.mobility.vehicle;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.mobility.events.vehicle.VehicleEvents.VehicleAssigned;
import com.mobility.events.vehicle.VehicleEvents.VehicleAssignmentFailed;
import com.mobility.vehicle.application.command.VehicleCommandService;
import com.mobility.vehicle.application.port.out.AssignmentRequestStore;
import com.mobility.vehicle.application.port.out.VehicleLock;
import com.mobility.vehicle.application.port.out.VehicleRepository;
import com.mobility.vehicle.domain.AssignmentRequest;
import com.mobility.vehicle.domain.Vehicle;
import com.mobility.vehicle.domain.VehicleStatus;

class VehicleCommandServiceTest {

    private final Map<String, Vehicle> vehicles = new LinkedHashMap<>();
    private final Map<String, AssignmentRequest> requests = new HashMap<>();
    private final Set<String> locked = new HashSet<>();
    private final List<Object> published = new ArrayList<>();
    private final Set<String> processed = new HashSet<>();

    private final VehicleRepository repository = new VehicleRepository() {
        public Optional<Vehicle> findById(String id) { return Optional.ofNullable(vehicles.get(id)); }
        public Optional<Vehicle> findBySubscriptionId(String sid) {
            return vehicles.values().stream().filter(v -> sid.equals(v.subscriptionId())).findFirst();
        }
        public List<Vehicle> findAvailableByGrade(String grade) {
            return vehicles.values().stream().filter(v -> v.grade().equals(grade) && v.isAvailable()).toList();
        }
        public List<Vehicle> findAll(VehicleStatus status) { return List.copyOf(vehicles.values()); }
        public void save(Vehicle v) { vehicles.put(v.id(), v); }
    };
    private final AssignmentRequestStore requestStore = new AssignmentRequestStore() {
        public void save(AssignmentRequest r) { requests.put(r.subscriptionId(), r); }
        public Optional<AssignmentRequest> find(String sid) { return Optional.ofNullable(requests.get(sid)); }
    };
    private final VehicleLock lock = new VehicleLock() {
        public boolean tryLock(String id, String owner) { return locked.add(id); }
        public void unlock(String id, String owner) { locked.remove(id); }
    };

    private final VehicleCommandService service = new VehicleCommandService(repository, requestStore, lock,
            (topic, key, event) -> published.add(event), (c, e) -> processed.add(c + e));

    @Test
    void 결제가_끝나면_같은_등급의_가용_차량을_배정한다() {
        repository.save(Vehicle.register("11바2233", "투싼", "SUV"));
        service.rememberRequest("e1", "sub-1", "SUV");

        service.assign("e2", "sub-1");

        assertThat(vehicles.get("11바2233").subscriptionId()).isEqualTo("sub-1");
        assertThat(published).singleElement().isInstanceOf(VehicleAssigned.class);
    }

    @Test
    void 가용_차량이_없으면_배정_실패를_발행한다() {
        repository.save(Vehicle.register("11바2233", "투싼", "SUV"));
        service.rememberRequest("e1", "sub-1", "SUV");
        service.rememberRequest("e2", "sub-2", "SUV");
        service.assign("e3", "sub-1");

        service.assign("e4", "sub-2");

        assertThat(published).last().isInstanceOf(VehicleAssignmentFailed.class);
    }

    @Test
    void 다른_요청이_락을_잡은_차량은_건너뛴다() {
        repository.save(Vehicle.register("78라1234", "아이오닉 5", "EV"));
        repository.save(Vehicle.register("90마5678", "아이오닉 6", "EV"));
        service.rememberRequest("e1", "sub-1", "EV");
        locked.add("78라1234");

        service.assign("e2", "sub-1");

        assertThat(vehicles.get("90마5678").subscriptionId()).isEqualTo("sub-1");
        assertThat(vehicles.get("78라1234").isAvailable()).isTrue();
    }

    @Test
    void 해지되면_차량을_반납한다() {
        repository.save(Vehicle.register("12가3456", "아반떼", "COMPACT"));
        service.rememberRequest("e1", "sub-1", "COMPACT");
        service.assign("e2", "sub-1");

        service.release("e3", "sub-1");

        assertThat(vehicles.get("12가3456").isAvailable()).isTrue();
    }
}
