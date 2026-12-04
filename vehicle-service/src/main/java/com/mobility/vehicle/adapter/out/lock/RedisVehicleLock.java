package com.mobility.vehicle.adapter.out.lock;

import java.time.Duration;
import java.util.List;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import com.mobility.vehicle.application.port.out.VehicleLock;

/**
 * Redis 분산 락: SET key owner NX PX 5000.
 * 락이 풀리지 않고 서비스가 죽어도 5초 뒤 자동으로 풀린다.
 * 해제는 Lua 스크립트로 "내가 잡은 락일 때만" 지운다.
 */
@Component
class RedisVehicleLock implements VehicleLock {

    private static final Duration TTL = Duration.ofSeconds(5);
    private static final DefaultRedisScript<Long> UNLOCK = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redis;

    RedisVehicleLock(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public boolean tryLock(String vehicleId, String owner) {
        return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key(vehicleId), owner, TTL));
    }

    @Override
    public void unlock(String vehicleId, String owner) {
        redis.execute(UNLOCK, List.of(key(vehicleId)), owner);
    }

    private static String key(String vehicleId) {
        return "lock:vehicle:" + vehicleId;
    }
}
