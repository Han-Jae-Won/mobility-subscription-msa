package com.mobility.monitor;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 세 토픽의 이벤트를 모두 받아 최근 1,000건을 메모리에 들고, 브라우저에 SSE로 밀어 준다.
 * 실행할 때마다 새 consumer group으로 처음부터 읽어서, 모니터를 늦게 띄워도 지난 흐름이 보인다.
 */
@Component
class EventStream {

    private static final int MAX = 1000;

    record MonitoredEvent(String eventId, String topic, int partition, long offset, String key, String type,
                          Instant occurredAt, JsonNode payload) {
    }

    private final Deque<MonitoredEvent> recent = new ArrayDeque<>();
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final JsonMapper json;

    EventStream(JsonMapper json) {
        this.json = json;
    }

    @KafkaListener(topics = {"subscription.events", "payment.events", "vehicle.events"},
            groupId = "event-monitor-#{T(java.util.UUID).randomUUID().toString()}",
            properties = "auto.offset.reset=earliest")
    void on(ConsumerRecord<String, String> record) {
        JsonNode node = json.readTree(record.value());
        MonitoredEvent event = new MonitoredEvent(text(node, "eventId"), record.topic(), record.partition(),
                record.offset(), record.key(), text(node, "type"),
                node.hasNonNull("occurredAt") ? Instant.parse(node.get("occurredAt").asString()) : Instant.now(),
                node.get("payload"));
        synchronized (recent) {
            recent.addLast(event);
            if (recent.size() > MAX) {
                recent.removeFirst();
            }
        }
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("event").data(event));
            } catch (IOException | IllegalStateException e) {
                emitters.remove(emitter);
            }
        }
    }

    List<MonitoredEvent> recent() {
        synchronized (recent) {
            return new ArrayList<>(recent);
        }
    }

    SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));
        emitters.add(emitter);
        return emitter;
    }

    void clear() {
        synchronized (recent) {
            recent.clear();
        }
    }

    private static String text(JsonNode node, String field) {
        return node.hasNonNull(field) ? node.get(field).asString() : null;
    }
}
