package com.mobility.subscription.application.port.in;

public interface TerminateSubscriptionUseCase {

    void terminate(String subscriptionId, String memberId);
}
