package com.mobility.subscription.adapter.out.persistence;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import com.mobility.subscription.application.port.out.ProcessedEventStore;

/**
 * 처리한 이벤트 ID 기록 (멱등 소비자).
 * 호출한 유스케이스의 트랜잭션 안에서 기록되므로, 처리가 롤백되면 기록도 같이 롤백된다.
 */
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
        // 동시에 같은 이벤트가 들어오면 커밋 시 키 충돌로 한쪽이 실패하고, 재시도 때 위 조회에 걸린다.
        mongo.insert(new ProcessedEvent(key, Instant.now()));
        return true;
    }
}
