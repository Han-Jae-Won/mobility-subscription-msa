package com.mobility.monitor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import tools.jackson.databind.JsonNode;

/**
 * 모니터 화면의 API.
 * 시뮬레이터 요청은 브라우저가 아니라 이 서버가 게이트웨이로 보낸다 (CORS 설정 없이 쓰려고).
 */
@RestController
@RequestMapping("/api/monitor")
class MonitorController {

    private final EventStream stream;
    private final RestClient gateway;

    MonitorController(EventStream stream, RestClient.Builder builder,
                      @Value("${monitor.gateway-url:http://127.0.0.1:8080}") String gatewayUrl) {
        this.stream = stream;
        this.gateway = builder.baseUrl(gatewayUrl).build();
    }

    @GetMapping("/events")
    List<EventStream.MonitoredEvent> events() {
        return stream.recent();
    }

    @DeleteMapping("/events")
    void clear() {
        stream.clear();
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter subscribe() {
        return stream.subscribe();
    }

    record SubscribeRequest(String memberId, String planId, int months) {
    }

    /** 미리 정한 시나리오: 신청한 구독 ID 목록을 돌려준다. */
    @PostMapping("/scenarios/{name}")
    Map<String, Object> scenario(@PathVariable String name) {
        String member = "sim-" + (System.currentTimeMillis() % 100000);
        List<Map<String, Object>> results = new ArrayList<>();
        switch (name) {
            case "happy" -> results.add(subscribe(new SubscribeRequest(member, "PLAN-EV", 3)));
            case "payment-failure" -> results.add(subscribe(new SubscribeRequest(member, "PLAN-SUV", 12)));
            case "vehicle-shortage" -> {
                results.add(subscribe(new SubscribeRequest(member, "PLAN-SUV", 3)));
                results.add(subscribe(new SubscribeRequest(member, "PLAN-SUV", 3)));
            }
            default -> throw new IllegalArgumentException("알 수 없는 시나리오: " + name);
        }
        return Map.of("scenario", name, "memberId", member, "results", results);
    }

    @PostMapping("/subscriptions")
    Map<String, Object> subscribe(@RequestBody SubscribeRequest request) {
        try {
            JsonNode body = gateway.post().uri("/api/subscriptions")
                    .header("X-Member-Id", request.memberId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("planId", request.planId(), "months", request.months()))
                    .retrieve().body(JsonNode.class);
            return Map.of("ok", true, "memberId", request.memberId(), "subscriptionId",
                    body.get("subscriptionId").asString());
        } catch (RestClientResponseException e) {
            return Map.of("ok", false, "status", e.getStatusCode().value(), "error", e.getResponseBodyAsString());
        }
    }

    record TerminateRequest(String memberId) {
    }

    @PostMapping("/subscriptions/{id}/terminate")
    Map<String, Object> terminate(@PathVariable String id, @RequestBody TerminateRequest request) {
        try {
            gateway.post().uri("/api/subscriptions/{id}/terminate", id)
                    .header("X-Member-Id", request.memberId()).retrieve().toBodilessEntity();
            return Map.of("ok", true);
        } catch (RestClientResponseException e) {
            return Map.of("ok", false, "status", e.getStatusCode().value(), "error", e.getResponseBodyAsString());
        }
    }

    @GetMapping("/plans")
    JsonNode plans() {
        return gateway.get().uri("/api/plans").retrieve().body(JsonNode.class);
    }

    @GetMapping("/vehicles")
    JsonNode vehicles() {
        return gateway.get().uri("/api/vehicles").retrieve().body(JsonNode.class);
    }

    @GetMapping("/subscriptions/{id}")
    JsonNode subscription(@PathVariable String id) {
        return gateway.get().uri("/api/subscriptions/{id}", id).retrieve().body(JsonNode.class);
    }
}
