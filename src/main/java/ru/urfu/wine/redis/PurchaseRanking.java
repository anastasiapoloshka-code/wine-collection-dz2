package ru.urfu.wine.redis;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.DefaultTypedTuple;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.urfu.wine.repository.PurchaseRepository;
import ru.urfu.wine.service.NotFoundException;
import ru.urfu.wine.web.ApiModels.RankedPurchase;
import ru.urfu.wine.domain.Purchase;

import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class PurchaseRanking {
    private static final String KEY = "wine:purchase:price";
    private static final Logger log = LoggerFactory.getLogger(PurchaseRanking.class);

    // Если ключ был очищен, один ZADD создал бы неполный рейтинг.
    private static final DefaultRedisScript<Long> ADD_IF_PRESENT = new DefaultRedisScript<>("""
            if redis.call('EXISTS', KEYS[1]) == 1 then
                redis.call('ZADD', KEYS[1], ARGV[1], ARGV[2])
                return 1
            end
            return 0
            """, Long.class);

    private final StringRedisTemplate redis;
    private final JdbcTemplate jdbc;
    private final PurchaseRepository purchases;
    private final AtomicBoolean rebuildRequired = new AtomicBoolean();

    public PurchaseRanking(StringRedisTemplate redis, JdbcTemplate jdbc, PurchaseRepository purchases) {
        this.redis = redis;
        this.jdbc = jdbc;
        this.purchases = purchases;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initialize() {
        rebuild();
    }

    @TransactionalEventListener
    public void purchaseCommitted(PurchaseRecorded event) {
        try {
            Long added = redis.execute(ADD_IF_PRESENT, List.of(KEY),
                    Long.toString(toKopecks(event.price())), Long.toString(event.id()));
            if (Long.valueOf(0).equals(added)) {
                rebuild();
            }
        } catch (DataAccessException error) {
            rebuildRequired.set(true);
            log.warn("Redis: покупка {} сохранена в PostgreSQL, рейтинг будет восстановлен", event.id(), error);
        }
    }

    @Transactional(readOnly = true)
    public List<RankedPurchase> top(int limit) {
        ensureRanking();
        var rows = redis.opsForZSet().reverseRangeWithScores(KEY, 0, limit - 1L);
        if (rows.isEmpty()) {
            return List.of();
        }

        List<Long> ids = rows.stream().map(row -> Long.valueOf(row.getValue())).toList();
        Map<Long, Purchase> byId = new HashMap<>();
        purchases.findAllById(ids).forEach(purchase -> byId.put(purchase.getId(), purchase));

        return ids.stream()
                .filter(byId::containsKey)
                .map(id -> RankedPurchase.from(byId.get(id)))
                .toList();
    }

    @Transactional(readOnly = true)
    public long place(long purchaseId) {
        if (!purchases.existsById(purchaseId)) {
            throw new NotFoundException("Покупка не найдена");
        }
        ensureRanking();
        Long position = redis.opsForZSet().reverseRank(KEY, Long.toString(purchaseId));
        if (position == null) {
            rebuild();
            position = redis.opsForZSet().reverseRank(KEY, Long.toString(purchaseId));
        }
        if (position == null) {
            throw new IllegalStateException("Не удалось восстановить место покупки в рейтинге");
        }
        return position + 1;
    }

    private void ensureRanking() {
        if (rebuildRequired.getAndSet(false) || !Boolean.TRUE.equals(redis.hasKey(KEY))) {
            try {
                rebuild();
            } catch (DataAccessException error) {
                rebuildRequired.set(true);
                throw error;
            }
        }
    }

    private void rebuild() {
        Set<TypedTuple<String>> rows = new HashSet<>(jdbc.query(
                "SELECT id, price FROM purchase",
                (result, row) -> new DefaultTypedTuple<>(result.getString("id"),
                        (double) toKopecks(result.getBigDecimal("price")))));
        if (!rows.isEmpty()) {
            redis.opsForZSet().add(KEY, rows);
        }
    }

    private static long toKopecks(BigDecimal price) {
        return price.movePointRight(2).longValueExact();
    }

    public record PurchaseRecorded(long id, BigDecimal price) {}
}
