package com.mobility.subscription.application.port.in;

import java.util.List;

import com.mobility.subscription.domain.Plan;

public interface GetPlansQuery {

    List<Plan> plans();
}
