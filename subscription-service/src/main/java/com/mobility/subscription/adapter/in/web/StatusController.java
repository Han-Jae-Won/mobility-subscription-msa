package com.mobility.subscription.adapter.in.web;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 게이트웨이 라우팅과 서비스 디스커버리 확인용. */
@RestController
public class StatusController {

    private final String instance;

    public StatusController(@Value("${spring.application.name}") String appName,
                            @Value("${HOSTNAME:local}") String host) {
        this.instance = appName + "@" + host;
    }

    @GetMapping("/api/subscription/status")
    public Map<String, String> status() {
        return Map.of("service", "subscription-service", "instance", instance, "status", "UP");
    }
}
