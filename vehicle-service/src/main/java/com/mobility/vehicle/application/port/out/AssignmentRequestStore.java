package com.mobility.vehicle.application.port.out;

import java.util.Optional;

import com.mobility.vehicle.domain.AssignmentRequest;

public interface AssignmentRequestStore {

    void save(AssignmentRequest request);

    Optional<AssignmentRequest> find(String subscriptionId);
}
