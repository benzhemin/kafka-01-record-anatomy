# Kafka topology patterns: choose from the side effect

Kafka is not the architecture. The side effect, recovery requirement, and
ordering scope choose the pattern.

## Command + transactional outbox

Use when a database state change and an event must not diverge.

```text
HTTP command → DB transaction
                  ├─ orders row
                  └─ outbox row (eventId, payload, status=NEW)
                                │
                    relay polls/CDC reads ──> Kafka
                                │                   │
                                └─ idempotent mark ─┘
```

The outbox eliminates the “DB committed but publish failed” and “published but
DB rolled back” windows. It does not eliminate duplicate delivery from the
relay; consumers still deduplicate `eventId`.

## Consume → transform → produce

If every input and output is Kafka, use a Kafka transaction or Kafka Streams
exactly-once processing. `read_committed` consumers see either all output plus
input offset commit, or neither.

```text
input topic ──> transactional processor ──> output topic
                       │                         │
                       └──── input offset commit ┘   atomic in Kafka
```

Do not claim this covers a payment gateway or email provider. Those require an
idempotency key at the provider and business compensation if the result is
ambiguous.

## CQRS projection and compaction

Use a compacted topic for the latest known state by key, not an immutable audit
trail. Tombstones (`key`, null value) eventually remove a key during compaction.

```text
account-7: OPEN → SUSPENDED → CLOSED → tombstone
              compacted topic retains latest meaningful state eventually
```

Keep the immutable event log separately when audit/replay matters. Compaction is
asynchronous; consumers must handle older records and tombstones correctly.

## Request/reply is exceptional

Kafka request/reply can suit long-running, resilient workflows, but a normal
synchronous query is usually simpler over HTTP/gRPC. Use correlation IDs,
timeouts, reply-topic ownership, and bounded outstanding requests if choosing it.
