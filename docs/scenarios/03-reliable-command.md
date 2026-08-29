# 03 — Reliable command publishing: retry without a second order

**Situation:** A mobile client times out after submitting checkout and retries. The API must not create a second command event.

## Run

```bash
scripts/send-order.sh replay-0001 customer-77 49.90
scripts/send-order.sh replay-0001 customer-77 49.90
# Same key, different body: intentionally rejected
scripts/send-order.sh replay-0001 customer-77 50.00
```

For a repeatable assertion, run `scripts/verify-idempotency.sh` while the normal application is running.

The first two calls return the same event. The third returns HTTP 409. Redis stores a fingerprint and ownership token; the producer waits for Kafka acknowledgement before caching completion.

```text
same client + same key + same body      → return saved response
same client + same key + different body → 409: ambiguous client bug
same client + new key                   → a new command
```

**Senior question:** Why is this still not an atomic Redis + Kafka transaction? Describe the crash after Kafka accepts the record and before Redis is completed. For a database-backed order, design the transactional outbox alternative.
