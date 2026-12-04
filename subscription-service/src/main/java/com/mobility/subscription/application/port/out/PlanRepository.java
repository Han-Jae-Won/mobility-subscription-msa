package com.mobility.subscription.application.port.out;

import java.util.List;
import java.util.Optional;

import com.mobility.subscription.domain.Plan;
import com.mobility.subscription.domain.PlanId;

public interface PlanRepository {

    List<Plan> findAll();

    Optional<Plan> findById(PlanId id);
}
