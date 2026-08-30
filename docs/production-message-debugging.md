# Production message debugging: trace one event without making the incident worse

This runbook answers four questions in order:

```text
1. Was the command accepted?       HTTP / database / outbox evidence
2. Is the event stored in Kafka?   topic + partition + offset evidence
3. Did each consumer process it?   consumer-group position + application effect
4. If not, why and how do we fix it safely?
```

Do not begin by resetting offsets, deleting a topic, or republishing a
dead-letter record. Those actions can remove evidence or repeat a charge, email,
reservation, or state transition. First capture the record identity, location,
group state, and side-effect evidence.

## A real incident, expressed as testable claims

At 10:03 a customer says, “I paid for order `O-812`, but stock was never
reserved.” The incident is not “Kafka is down” until evidence says so.

```text
customer request
   │ requestId / idempotency key
   ▼
order service ── eventId ──> orders.created.v1 [P?, offset ?]
                                      │
                                      ├─ inventory group ──> reservation row / event inbox
                                      ├─ billing group   ──> payment-provider idempotency key
                                      └─ analytics group ──> warehouse/event lake
```

For this repository, capture `Idempotency-Key`, `eventId`, `orderId`, topic,
partition, offset, consumer group, and inventory Redis projection keys. In
production, capture the same fields in structured logs, traces, and durable
consumer-side inbox/business state.

## Safety rules

| Safe immediately | Requires an approved recovery plan |
| --- | --- |
| Describe metadata; read one record; query logs, metrics, and business state. | Reset group offsets; replay into a live side-effecting group; alter retention; delete a topic. |
| Use an isolated inspection group with auto-commit disabled. | Change partitions without reviewing ordering; relax min ISR, TLS, or ACLs under pressure. |
| Stop a broken producer/consumer deployment to limit damage. | Manually republish DLT data before proving side-effect idempotency. |

Never paste unredacted PII, payment data, or secrets from event values/headers
into a ticket. Record identifiers, error class, partition, offset, schema
version, and a redacted payload hash instead.

## Step 0 — Preserve the evidence

Record this before changing anything:

```text
incident ID:        INC-1234
time range (UTC):   2026-08-30T02:00Z .. 2026-08-30T03:00Z
business key:       O-812
event ID:           3c3d...
topic / P / offset: orders.created.v1 / 2 / 18442
affected group:     inventory-service
side effect:        inventory reservation missing
```

Ask who is authorized to read the record and whether it contains regulated
data. A Kafka record can outlive the original request and be visible to many
services.

## Step 1 — Prove command acceptance

Search order-service logs/traces by request and idempotency key. The expected
proof determines the next safe action:

| Result | Meaning | Next step |
| --- | --- | --- |
| 2xx response and `eventId` | Producer path claims success. | Locate Kafka record by event ID/order key. |
| Timeout/no response | Client may have retried. | Query original idempotency/outbox/order state; do not use a new key. |
| 4xx conflict | Same idempotency key was reused with another body. | Correct caller; do not force replay. |
| 5xx before acknowledgement | Acceptance is unknown. | Query durable command/outbox state; retry only with same key. |

In this lab, `scripts/verify-idempotency.sh` proves replay returns the original
event ID. It does not prove an external consumer effect happened exactly once.

## Step 2 — Check broker/topic health

### Local lab

```bash
scripts/diagnose.sh inventory-service
```

Expected: topic metadata reports three partitions; group output reports current
offset, log-end-offset, and lag; readiness is `UP` when metadata is usable.

### Production command pattern

Run from a controlled admin host with the approved TLS/SASL config, not from an
arbitrary laptop:

```bash
kafka-topics.sh --bootstrap-server <bootstrap> --command-config <admin.properties> \
  --describe --topic orders.created.v1

kafka-consumer-groups.sh --bootstrap-server <bootstrap> --command-config <admin.properties> \
  --describe --group inventory-service
```

```text
Leader/ISR healthy + normal record rate → continue to record/group evidence
No leader / under-replicated partition  → broker/platform incident; protect durability
Topic absent / authorization error      → provisioning, ACL, listener, or identity issue
```

The lab has replication factor 1 only to run on one broker. It is not a
production durability design.

## Step 3 — Locate and inspect the stored message

Kafka is an append log, not a database with `WHERE eventId = ...`. The fastest
route is partition/offset from producer logs, tracing, outbox relay metadata, or
consumer failure headers. If only an event ID is known, scan with an isolated
inspection consumer or approved indexing tool; never attach an ad-hoc consumer
to a business group.

### Exact local lookup

```bash
scripts/inspect-record.sh orders.created.v1 2 18442
```

Expected output shape:

```text
CreateTime:...  Partition:2  Offset:18442  key=O-812  headers=[...]
{"eventId":"3c3d...","orderId":"O-812",...}
```

The script disables auto-commit and reads exactly one record. It needs a known
location because Kafka does not index arbitrary JSON fields.

### Bounded partition inspection

```bash
docker exec kafka-order-workflow /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server kafka:29092 --topic orders.created.v1 --partition 2 --offset 18400 \
  --max-messages 50 --consumer-property enable.auto.commit=false \
  --property print.key=true --property print.partition=true --property print.offset=true \
  --property print.headers=true --property print.timestamp=true
```

For a real cluster, replace bootstrap/config with an approved restricted admin
principal. Bound inspection by offset/count: retained topics can be huge and
their values may be sensitive.

| Capture | Why |
| --- | --- |
| Topic/partition/offset | Immutable location while the record is retained. |
| Key | Ordering lane and possible hot-key evidence. |
| Event ID/schema version | Dedupe and compatibility evidence. |
| Timestamp | Compare producer, broker, and consumer-effect timing. |
| Headers | Trace/type/retry context; check for accidental sensitive data. |
| Redacted value | Contract/business-field validation. |

## Step 4 — Prove consumer-group progress

For a partition, the important positions are:

```text
committed offset: next position this group will read
log end offset:   newest record appended to the partition
lag:              log end - committed offset
```

If the record is P2/18442:

```text
committed P2 <= 18442 → group has not durably advanced past it
committed P2 > 18442  → group claims it processed/committed past it
no group/offset       → wrong/new group, expired offset, or no consumption
```

This is not proof of an external effect. A consumer can charge, crash before
commit, then repeat. Use a durable inbox or provider idempotency key.

```text
P2/18442
  ├─ committed=18440 → likely waiting/retrying; inspect consumer
  ├─ committed=18443 → query durable inbox/business state by eventId
  └─ DLT source=P2/18442 → classify failure before replay
```

## Step 5 — Validate the business effect

Query authoritative state, not only logs. This lab’s teaching projection uses:

```bash
docker exec redis-order-workflow redis-cli GET inventory:processed:<eventId>
docker exec redis-order-workflow redis-cli GET inventory:order:<orderId>
```

Expected success: both keys exist and identify the same event/order. In a real
inventory service, query a reservation row and processed-event inbox in one
database transaction. For payments, query by provider idempotency key; for
email, query the provider delivery record.

## Step 6 — DLT diagnosis and controlled recovery

An error handler should preserve original topic/partition/offset and exception
metadata in DLT headers. Capture them before replay:

```text
source:      orders.created.v1 / P2 / 18442
exception:   IllegalArgumentException
category:    deterministic contract/data error
effect:      no reservation key exists
owner:       inventory team
fix:         producer validation + corrected event
recovery:    approved idempotent corrected-event workflow
```

| Cause | Safe recovery | Do not |
| --- | --- | --- |
| Temporary downstream timeout | Fix dependency; retry through idempotent path. | Bulk republish before checking side effect. |
| Invalid payload/schema | Fix producer/contract; create corrected version. | Replay invalid bytes repeatedly. |
| Consumer bug | Deploy fix; replay affected locations with inbox protection. | Reset whole group to earliest. |
| ACL/topic misconfiguration | Fix platform configuration; resume group. | Delete source/DLT evidence. |

Run the lab exercise with `scripts/run-dlt-lab.sh` and
`scripts/run-dlt-case.sh`. Its isolated group prevents a normal consumer from
receiving the test record first.

## Common issues: symptom to first check

| Symptom | Common causes | First safe evidence |
| --- | --- | --- |
| Producer timeout | Bad advertised listener, outage, ISR/quota, TLS/SASL | Producer error class, topic describe, broker/network metrics. |
| HTTP 2xx but no record | Wrong topic/cluster, send not awaited, stalled outbox | Producer/outbox event ID and exact P/O. |
| Lag grows everywhere | Consumer capacity/downstream bottleneck | Per-partition lag and dependency latency. |
| One partition delayed | Hot key, poison/slow record | Partition throughput/key distribution and exact record. |
| Rebalance loop | Crash, deploy/autoscale churn, poll interval breach | Member lifecycle, rebalance rate, processing duration. |
| Committed past record; effect missing | Commit before effect, wrong DB/tenant, failed async work | Durable inbox/business state by event ID. |
| Duplicate effect | Crash after effect before commit, non-idempotent replay | Provider/inbox key and commit/effect timeline. |
| DLT grows | Bad schema/data, code bug, unavailable dependency | Original headers, exception class, DLT rate/age. |
| New consumer misses history | Existing offsets or reset-policy misconception | Group offset history; isolated replay group. |
| Container cannot connect | Wrong `localhost`/advertised listener | Client network versus advertised listener/DNS. |

## Validation criteria after the fix

Do not close an incident because lag reaches zero. Validate each boundary:

```text
[ ] representative command is accepted
[ ] expected event is visible at recorded topic/P/offset
[ ] group commits only after durable processing
[ ] authoritative business effect exists once for eventId
[ ] DLT rate returns to baseline; old DLT records have disposition/owner
[ ] dashboards show normal latency, partition lag, and ISR
[ ] replay/rollback decision records affected offsets and owner
```

For high-risk effects, first use a new canary key. Preserve timeline and exact
offsets for later reconciliation.
