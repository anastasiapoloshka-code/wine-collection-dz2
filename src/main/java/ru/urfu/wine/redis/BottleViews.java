package ru.urfu.wine.redis;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BottleViews {
    // INCR и установка TTL выполняются атомарно. Повторный просмотр сохраняет исходный TTL.
    private static final DefaultRedisScript<Long> INCREMENT_WITH_TTL = new DefaultRedisScript<>("""
            local count = redis.call('INCR', KEYS[1])
            if count == 1 then
                redis.call('EXPIRE', KEYS[1], 3600)
            end
            return count
            """, Long.class);

    private final StringRedisTemplate redis;

    public BottleViews(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void record(long bottleId) {
        redis.execute(INCREMENT_WITH_TTL, List.of(key(bottleId)));
    }

    public long count(long bottleId) {
        String value = redis.opsForValue().get(key(bottleId));
        return value == null ? 0 : Long.parseLong(value);
    }

    private String key(long bottleId) {
        return "wine:bottle:views:" + bottleId;
    }
}
