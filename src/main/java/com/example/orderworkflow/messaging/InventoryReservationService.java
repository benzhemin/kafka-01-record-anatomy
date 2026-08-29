package com.example.orderworkflow.messaging;

import com.example.orderworkflow.event.OrderCreatedEvent;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

/**
 * A deliberately small durable projection for the lab. One Lua call records both
 * the processed event and order reservation, so a consumer retry cannot reserve
 * the same event twice. In a real service these two writes belong in the
 * inventory database transaction, usually guarded by a unique processed-event
 * constraint—not in a separate Redis cache.
 */
@Service
class InventoryReservationService {
    private static final DefaultRedisScript<String> RESERVE_ONCE = new DefaultRedisScript<>(
            "if redis.call('EXISTS', KEYS[1]) == 1 then return 'DUPLICATE' end; "
                    + "if redis.call('EXISTS', KEYS[2]) == 1 then return 'CONFLICT' end; "
                    + "redis.call('SET', KEYS[1], ARGV[1], 'EX', ARGV[3]); "
                    + "redis.call('SET', KEYS[2], ARGV[2], 'EX', ARGV[3]); return 'NEW';",
            String.class);

    private final StringRedisTemplate redis;
    private final Duration reservationTtl;

    InventoryReservationService(StringRedisTemplate redis,
                                @Value("${app.inventory.reservation-ttl}") Duration reservationTtl) {
        this.redis = redis;
        this.reservationTtl = reservationTtl;
    }

    ReservationResult reserve(OrderCreatedEvent event) {
        String result = redis.execute(RESERVE_ONCE,
                List.of("inventory:processed:" + event.eventId(), "inventory:order:" + event.orderId()),
                event.orderId(), event.eventId(), Long.toString(reservationTtl.toSeconds()));
        return switch (result == null ? "" : result) {
            case "NEW" -> ReservationResult.NEW;
            case "DUPLICATE" -> ReservationResult.DUPLICATE;
            case "CONFLICT" -> throw new IllegalStateException(
                    "Inventory already has a reservation for order " + event.orderId());
            default -> throw new IllegalStateException("Unexpected inventory reservation result: " + result);
        };
    }

    enum ReservationResult { NEW, DUPLICATE }
}
