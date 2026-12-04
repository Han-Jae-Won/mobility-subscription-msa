package com.mobility.subscription.application.port.out;

public interface ProcessedEventStore {

    /** 처음 보는 이벤트면 기록하고 true, 이미 처리했으면 false. */
    boolean markProcessed(String consumer, String eventId);
}
