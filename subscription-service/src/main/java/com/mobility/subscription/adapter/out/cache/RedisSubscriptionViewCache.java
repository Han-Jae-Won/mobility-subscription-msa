package com.mobility.subscription.adapter.out.cache;

import java.time.Duration;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import com.mobility.subscription.application.port.out.SubscriptionViewCache;
import com.mobility.subscription.application.query.SubscriptionView;

import tools.jackson.databind.json.JsonMapper;

/**
 * 조회 모델 캐시 (Cache-Aside, TTL 10분).
 * Redis가 죽어도 조회는 MongoDB로 계속되도록 캐시 오류는 삼킨다.
 */
@Component
class RedisSubscriptionViewCache implements SubscriptionViewCache {

    private static final Logger log = LoggerFactory.getLogger(RedisSubscriptionViewCache.class);
    private static final Duration TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redis;
    private final JsonMapper json;

    RedisSubscriptionViewCache(StringRedisTemplate redis, JsonMapper json) {
        this.redis = redis;
        this.json = json;
    }

    @Override
    public Optional<SubscriptionView> get(String subscriptionId) {
        try {
            String value = redis.opsForValue().get(key(subscriptionId));
            return Optional.ofNullable(value).map(v -> json.readValue(v, SubscriptionView.class));
        } catch (RuntimeException e) {
            log.warn("cache get failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public void put(SubscriptionView view) {
        try {
            redis.opsForValue().set(key(view.subscriptionId()), json.writeValueAsString(view), TTL);
        } catch (RuntimeException e) {
            log.warn("cache put failed: {}", e.getMessage());
        }
    }

    @Override
    public void evict(String subscriptionId) {
        try {
            redis.delete(key(subscriptionId));
        } catch (RuntimeException e) {
            log.warn("cache evict failed: {}", e.getMessage());
        }
    }

    private static String key(String subscriptionId) {
        return "subscription:view:" + subscriptionId;
    }
}
