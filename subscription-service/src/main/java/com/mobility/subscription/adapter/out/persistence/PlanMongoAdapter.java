package com.mobility.subscription.adapter.out.persistence;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import com.mobility.subscription.application.port.out.PlanRepository;
import com.mobility.subscription.domain.Money;
import com.mobility.subscription.domain.Plan;
import com.mobility.subscription.domain.PlanId;

/** 플랜 저장소. 비어 있으면 시작할 때 데모용 플랜 3개를 넣는다. */
@Component
class PlanMongoAdapter implements PlanRepository, ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PlanMongoAdapter.class);

    private final MongoTemplate mongo;

    PlanMongoAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public List<Plan> findAll() {
        return mongo.find(new Query().with(Sort.by("monthlyFee")), PlanDocument.class).stream()
                .map(this::toDomain).toList();
    }

    @Override
    public Optional<Plan> findById(PlanId id) {
        return Optional.ofNullable(mongo.findById(id.value(), PlanDocument.class)).map(this::toDomain);
    }

    @Override
    public void run(ApplicationArguments args) {
        if (mongo.count(new Query(), PlanDocument.class) > 0) {
            return;
        }
        mongo.insertAll(List.of(
                new PlanDocument("PLAN-COMPACT", "소형 세단 월 구독", "COMPACT", BigDecimal.valueOf(590_000), 1),
                new PlanDocument("PLAN-EV", "전기차 월 구독", "EV", BigDecimal.valueOf(790_000), 3),
                new PlanDocument("PLAN-SUV", "중형 SUV 월 구독", "SUV", BigDecimal.valueOf(890_000), 3)));
        log.info("데모 플랜 3개를 넣었습니다");
    }

    private Plan toDomain(PlanDocument d) {
        return new Plan(new PlanId(d.id()), d.name(), d.vehicleGrade(), new Money(d.monthlyFee()), d.minMonths());
    }
}
