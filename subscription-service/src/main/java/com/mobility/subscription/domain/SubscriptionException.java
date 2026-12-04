package com.mobility.subscription.domain;

/** 도메인 규칙 위반. 웹 어댑터에서 409로 바뀐다. */
public class SubscriptionException extends RuntimeException {
    public SubscriptionException(String message) {
        super(message);
    }
}
