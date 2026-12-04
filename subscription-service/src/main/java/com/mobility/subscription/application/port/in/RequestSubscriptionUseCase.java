package com.mobility.subscription.application.port.in;

import com.mobility.subscription.domain.SubscriptionId;

public interface RequestSubscriptionUseCase {

    SubscriptionId request(Command command);

    record Command(String memberId, String planId, int months) {
    }
}
