package com.example.orderworkflow.idempotency;

import com.example.orderworkflow.event.OrderCreatedEvent;

record IdempotencyRecord(
        IdempotencyState state,
        String requestFingerprint,
        String ownerToken,
        OrderCreatedEvent response
) { }
