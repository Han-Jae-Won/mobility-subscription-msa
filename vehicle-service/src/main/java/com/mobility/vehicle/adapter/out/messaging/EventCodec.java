package com.mobility.vehicle.adapter.out.messaging;

import org.springframework.stereotype.Component;

import com.mobility.events.EventEnvelope;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
public class EventCodec {

    private final JsonMapper json;

    public EventCodec(JsonMapper json) {
        this.json = json;
    }

    public String encode(EventEnvelope<?> envelope) {
        return json.writeValueAsString(envelope);
    }

    public Decoded decode(String message) {
        JsonNode node = json.readTree(message);
        return new Decoded(node.get("eventId").asString(), node.get("type").asString(), node.get("payload"));
    }

    public <T> T payload(Decoded decoded, Class<T> type) {
        return json.treeToValue(decoded.payload(), type);
    }

    public record Decoded(String eventId, String type, JsonNode payload) {
    }
}
