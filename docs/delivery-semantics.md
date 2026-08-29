# Delivery semantics: name the failure window

“Exactly once” is not a property you obtain by setting a single flag. State the boundary first: Kafka append, Kafka read-process-write, or an external side effect.

```text
HTTP command
    │ acquire Redis ownership
    ▼
produce ── broker acknowledgement ──> mark command COMPLETED
    │                                      │
    │ failure before ack                    └─ retry returns stored result
    ▼
delete PROCESSING so caller can retry
```

This repository uses `acks=all` and producer idempotence. These protect retries by a producer session from creating duplicate log records and require the leader to wait for the in-sync replica policy. They do not atomically commit Redis plus Kafka. The small residual window is a learning point: if Kafka succeeds but the process dies before Redis is marked completed, a retry can publish another event. For an authoritative database command, use an **outbox**: write domain state and an unsent event in one database transaction, then relay it idempotently.

## Consumer side: at least once is the normal baseline

```text
poll record → execute side effect → commit offset
     │                 │
     │ crash           └─ crash: effect may repeat
     ▼
record is retried
```

The consumer must store/recognize `eventId` in the same transaction as its business update, or make the write naturally idempotent (for example, `INSERT ... ON CONFLICT DO NOTHING` against a processed-event key). Commit only after that durable work finishes.

The lab makes this visible with a Redis Lua projection: it records `eventId` and
the order reservation atomically, then the listener commits its offset. It is a
teaching analogue for the real database transaction; Redis is not presented as
the authoritative inventory store for a production system.

Kafka transactions can make consume-transform-produce atomic when every output is Kafka and consumers read with `isolation.level=read_committed`. They do not atomically include an email provider, payment gateway, or normal database. For those, use idempotency, outbox/inbox, and compensating business workflows.

## Retry versus DLT

Retry transient faults (a timeout or a temporarily unavailable downstream). Avoid repeatedly retrying deterministic faults (bad contract, invalid data): after bounded attempts, publish the original record to a dead-letter topic and alert. A DLT preserves evidence; it is not a trash can. Every DLT must have an owner, dashboard, retention, replay procedure, and fix-forward policy.
