package com.mobility.vehicle.adapter.out.persistence;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import com.mobility.vehicle.application.port.out.AssignmentRequestStore;
import com.mobility.vehicle.application.port.out.VehicleRepository;
import com.mobility.vehicle.domain.AssignmentRequest;
import com.mobility.vehicle.domain.Vehicle;
import com.mobility.vehicle.domain.VehicleStatus;

/** 차량, 배정 요청 저장소. 비어 있으면 데모 차량 6대를 넣는다 (SUV는 1대뿐이라 차량 부족 시나리오를 만들 수 있다). */
@Component
class VehicleMongoAdapter implements VehicleRepository, AssignmentRequestStore, ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(VehicleMongoAdapter.class);

    @Document("vehicles")
    record VehicleDocument(@Id String id, String plateNumber, String model, @Indexed String grade, String status,
                           @Indexed String subscriptionId, @Version Long version) {
    }

    @Document("assignment_requests")
    record AssignmentRequestDocument(@Id String subscriptionId, String grade) {
    }

    private final MongoTemplate mongo;

    VehicleMongoAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Optional<Vehicle> findById(String id) {
        return Optional.ofNullable(mongo.findById(id, VehicleDocument.class)).map(this::toDomain);
    }

    @Override
    public Optional<Vehicle> findBySubscriptionId(String subscriptionId) {
        return Optional.ofNullable(mongo.findOne(Query.query(Criteria.where("subscriptionId").is(subscriptionId)),
                VehicleDocument.class)).map(this::toDomain);
    }

    @Override
    public List<Vehicle> findAvailableByGrade(String grade) {
        Query query = Query.query(Criteria.where("grade").is(grade).and("status").is(VehicleStatus.AVAILABLE.name()))
                .with(Sort.by("plateNumber"));
        return mongo.find(query, VehicleDocument.class).stream().map(this::toDomain).toList();
    }

    @Override
    public List<Vehicle> findAll(VehicleStatus status) {
        Query query = status == null ? new Query() : Query.query(Criteria.where("status").is(status.name()));
        return mongo.find(query.with(Sort.by("grade", "plateNumber")), VehicleDocument.class).stream()
                .map(this::toDomain).toList();
    }

    @Override
    public void save(Vehicle v) {
        mongo.save(new VehicleDocument(v.id(), v.plateNumber(), v.model(), v.grade(), v.status().name(),
                v.subscriptionId(), v.version()));
    }

    @Override
    public void save(AssignmentRequest request) {
        mongo.save(new AssignmentRequestDocument(request.subscriptionId(), request.grade()));
    }

    @Override
    public Optional<AssignmentRequest> find(String subscriptionId) {
        return Optional.ofNullable(mongo.findById(subscriptionId, AssignmentRequestDocument.class))
                .map(d -> new AssignmentRequest(d.subscriptionId(), d.grade()));
    }

    @Override
    public void run(ApplicationArguments args) {
        if (mongo.count(new Query(), VehicleDocument.class) > 0) {
            return;
        }
        List.of(Vehicle.register("12가3456", "아반떼", "COMPACT"),
                Vehicle.register("34나5678", "아반떼", "COMPACT"),
                Vehicle.register("56다7890", "캐스퍼", "COMPACT"),
                Vehicle.register("78라1234", "아이오닉 5", "EV"),
                Vehicle.register("90마5678", "아이오닉 6", "EV"),
                Vehicle.register("11바2233", "투싼", "SUV")).forEach(this::save);
        log.info("데모 차량 6대를 넣었습니다");
    }

    private Vehicle toDomain(VehicleDocument d) {
        return Vehicle.reconstitute(d.id(), d.plateNumber(), d.model(), d.grade(), VehicleStatus.valueOf(d.status()),
                d.subscriptionId(), d.version());
    }
}
