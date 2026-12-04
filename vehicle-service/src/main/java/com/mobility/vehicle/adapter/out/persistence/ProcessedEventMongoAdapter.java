package com.mobility.vehicle.adapter.out.persistence;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import com.mobility.vehicle.application.port.out.ProcessedEventStore;

@Component
class ProcessedEventMongoAdapter implements ProcessedEventStore {

    @Document("processed_events")
    record ProcessedEvent(@Id String id, Instant processedAt) {
    }

    private final MongoTemplate mongo;

    ProcessedEventMongoAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public boolean markProcessed(String consumer, String eventId) {
        String key = consumer + ":" + eventId;
        if (mongo.findById(key, ProcessedEvent.class) != null) {
            return false;
        }
        mongo.insert(new ProcessedEvent(key, Instant.now()));
        return true;
    }
}
