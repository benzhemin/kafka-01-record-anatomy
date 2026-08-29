package com.example.orderworkflow.idempotency;

import com.example.orderworkflow.api.CreateOrderRequest;
import com.example.orderworkflow.event.OrderCreatedEvent;
import com.example.orderworkflow.messaging.OrderEventProducer;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

@Service
public class IdempotencyService {
    private static final Pattern KEY_PATTERN = Pattern.compile("[A-Za-z0-9._:-]{8,128}");
    private static final Pattern CLIENT_PATTERN = Pattern.compile("[A-Za-z0-9._:-]{1,128}");

    private static final DefaultRedisScript<Long> COMPLETE_IF_OWNER = new DefaultRedisScript<>(
            "local v=redis.call('GET', KEYS[1]); "
                    + "if not v or not string.find(v, ARGV[1], 1, true) then return 0 end; "
                    + "redis.call('SET', KEYS[1], ARGV[2], 'EX', ARGV[3]); return 1;", Long.class);
    private static final DefaultRedisScript<Long> DELETE_IF_OWNER = new DefaultRedisScript<>(
            "local v=redis.call('GET', KEYS[1]); "
                    + "if not v or not string.find(v, ARGV[1], 1, true) then return 0 end; "
                    + "return redis.call('DEL', KEYS[1]);", Long.class);

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final OrderEventProducer producer;
    private final Duration processingTtl;
    private final Duration completedTtl;

    public IdempotencyService(StringRedisTemplate redis, ObjectMapper objectMapper, OrderEventProducer producer,
                              @Value("${app.idempotency.processing-ttl}") Duration processingTtl,
                              @Value("${app.idempotency.completed-ttl}") Duration completedTtl) {
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.producer = producer;
        this.processingTtl = processingTtl;
        this.completedTtl = completedTtl;
    }

    public OrderCreatedEvent execute(String clientId, String commandKey, CreateOrderRequest request) {
        validate(clientId, commandKey, request);
        String redisKey = redisKey(clientId, commandKey);
        String fingerprint = fingerprint(request);
        String ownerToken = UUID.randomUUID().toString();
        IdempotencyRecord processing = new IdempotencyRecord(
                IdempotencyState.PROCESSING, fingerprint, ownerToken, null);

        Boolean acquired = redis.opsForValue().setIfAbsent(redisKey, json(processing), processingTtl);
        if (!Boolean.TRUE.equals(acquired)) return existingResult(redisKey, fingerprint);

        try {
            OrderCreatedEvent event = new OrderCreatedEvent(
                    UUID.randomUUID().toString(), UUID.randomUUID().toString(), request.customerId(),
                    request.totalAmount(), Instant.now());
            producer.publish(event).join(); // Do not cache a successful response until Kafka acknowledges it.
            IdempotencyRecord completed = new IdempotencyRecord(
                    IdempotencyState.COMPLETED, fingerprint, ownerToken, event);
            Long updated = redis.execute(COMPLETE_IF_OWNER, java.util.List.of(redisKey), ownerToken,
                    json(completed), Long.toString(completedTtl.toSeconds()));
            if (!Long.valueOf(1L).equals(updated)) throw new IdempotencyInProgressException();
            return event;
        } catch (RuntimeException exception) {
            redis.execute(DELETE_IF_OWNER, java.util.List.of(redisKey), ownerToken);
            throw exception;
        }
    }

    private OrderCreatedEvent existingResult(String redisKey, String fingerprint) {
        String value = redis.opsForValue().get(redisKey);
        if (value == null) throw new IdempotencyInProgressException();
        IdempotencyRecord record = fromJson(value);
        if (!record.requestFingerprint().equals(fingerprint)) {
            throw new IdempotencyConflictException("Idempotency-Key was reused with a different request body.");
        }
        if (record.state() == IdempotencyState.COMPLETED) return record.response();
        throw new IdempotencyInProgressException();
    }

    private void validate(String clientId, String commandKey, CreateOrderRequest request) {
        if (!CLIENT_PATTERN.matcher(clientId).matches()) throw new IdempotencyConflictException("Invalid X-Client-Id.");
        if (!KEY_PATTERN.matcher(commandKey).matches()) throw new IdempotencyConflictException(
                "Idempotency-Key must contain 8-128 letters, digits, dots, underscores, colons, or hyphens.");
        if (request.customerId() == null || request.customerId().isBlank() || request.totalAmount() == null
                || request.totalAmount().signum() <= 0) throw new IdempotencyConflictException("Invalid order request.");
    }

    private String redisKey(String clientId, String commandKey) {
        return "idempotency:orders:" + sha256(clientId) + ":" + commandKey;
    }

    private String fingerprint(CreateOrderRequest request) {
        return sha256(request.customerId() + "\u0000" + request.totalAmount().stripTrailingZeros().toPlainString());
    }

    private String json(IdempotencyRecord record) {
        try { return objectMapper.writeValueAsString(record); }
        catch (JsonProcessingException exception) { throw new IllegalStateException("Cannot store idempotency record", exception); }
    }

    private IdempotencyRecord fromJson(String value) {
        try { return objectMapper.readValue(value, IdempotencyRecord.class); }
        catch (JsonProcessingException exception) { throw new IllegalStateException("Cannot read idempotency record", exception); }
    }

    private String sha256(String input) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(input.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }
}
