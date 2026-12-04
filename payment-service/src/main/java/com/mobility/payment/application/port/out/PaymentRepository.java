package com.mobility.payment.application.port.out;

import java.util.List;
import java.util.Optional;

import com.mobility.payment.domain.Payment;

public interface PaymentRepository {

    Optional<Payment> findBySubscriptionId(String subscriptionId);

    List<Payment> findAllBySubscriptionId(String subscriptionId);

    void save(Payment payment);
}
