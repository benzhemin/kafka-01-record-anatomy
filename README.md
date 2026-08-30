# Kafka mastery lab: from first record to production reasoning

This is a runnable, scenario-led Spring Boot Kafka repository. It is deliberately small enough to inspect in one sitting and serious enough to teach production decisions: partition ordering, durable producer acknowledgement, consumer retry and dead-lettering, idempotent HTTP commands, topic ownership, and readiness.

The capstone is an order service. An HTTP command becomes an immutable `OrderCreatedEvent`, Kafka distributes it, and the inventory service consumes it.

```text
                    synchronous command path
client ── POST + Idempotency-Key ──> order-service ── acks=all ──> Kafka
                                       │                 │
                                       ▼                 └─ key=orderId selects one partition
                              Redis idempotency record
                              PROCESSING → COMPLETED

                    asynchronous business path
orders.created.v1 (3 partitions) ──> inventory-service group ──> reserve stock
           │                                   │
           └─ append-only log                  ├─ success: commit offset
                                               └─ fail: retry → .DLT
```

## Start here

Requirements: Docker Desktop and curl. Java 21 + Gradle makes iteration faster; without them `scripts/run-app.sh` builds and runs the provided Docker image. The repository uses a single-node Kafka only for learning; do not copy its replication settings to production.

```bash
scripts/setup.sh
# In another terminal:
scripts/run-app.sh
# In a third terminal, once readiness returns UP:
scripts/verify.sh
```

Run `scripts/test.sh` for the clean unit-test and package gate; it uses the same Docker build stage as the runtime image when Gradle is not installed.

Run one command yourself, then run it again with the same key. The response should be replayed, rather than creating a second event.

```bash
scripts/send-order.sh order-demo-0001 customer-42 49.90
scripts/send-order.sh order-demo-0001 customer-42 49.90
```

Use `scripts/diagnose.sh` whenever a scenario does not match expectation. `scripts/stop.sh` preserves local data; `scripts/reset-lab.sh` removes the lab's compose volumes and starts the progression from a clean state.

Before the first run, use `scripts/preflight.sh`. See [scripts and decisions](docs/scripts-and-decisions.md) for every command’s logic, evidence, and decision purpose.

Level 4 has its own executable drill: stop the normal app, run `scripts/run-dlt-lab.sh` in one terminal, then `scripts/run-dlt-case.sh` in another.

## Learning route

| Level | Scenario | What to prove |
| --- | --- | --- |
| 1 | [Record anatomy](docs/scenarios/01-record-anatomy.md) | Key, value, header, partition, and offset have different jobs. |
| 2 | [Order and consumer groups](docs/scenarios/02-order-and-groups.md) | Ordering is partition-scoped; groups share work while groups replay independently. |
| 3 | [Reliable command publishing](docs/scenarios/03-reliable-command.md) | Acknowledged delivery and deduplicated commands solve different failure windows. |
| 4 | [Retries and DLTs](docs/scenarios/04-retry-and-dlt.md) | A poison record is isolated without silently losing the evidence. |
| 5 | [Operations drill](docs/scenarios/05-operations-drill.md) | Lag, bad metadata, and a missing application have distinct evidence and responses. |
| 6 | [Production design review](docs/scenarios/06-production-design.md) | Choose topology, contracts, transactions, security, and SLOs from constraints (`scripts/review-production.sh`). |

Read [Kafka foundations](docs/kafka-foundations.md) alongside levels 1–2, [delivery semantics](docs/delivery-semantics.md) alongside levels 3–4, and [operations](docs/operations.md) before level 5. The final [production checklist](docs/production-checklist.md) is the senior-level review gate.

Senior-level reference chapters: [event contracts](docs/event-contracts.md), [topology patterns](docs/topology-patterns.md), and [resilience & disaster recovery](docs/resilience-and-dr.md).

Operational depth: [observability](docs/observability.md), [security & governance](docs/security-and-governance.md), [performance & capacity](docs/performance-and-capacity.md), and the [mastery checklist](docs/mastery-checklist.md).

For real incident response, use the detailed [production message debugging runbook](docs/production-message-debugging.md): locate a stored record, prove consumer progress and business effects, investigate DLTs, and validate a safe fix.

Use the [six-week mastery roadmap](docs/learning-roadmap.md) to turn this lab into a paced practice plan with evidence-based exit gates.

## Repository map

```text
src/main/java/.../api             HTTP command boundary
src/main/java/.../idempotency     Redis ownership and replay state machine
src/main/java/.../messaging       producer, consumer, topics, retry/DLT, readiness
src/main/java/.../event           immutable wire contract
scripts/                          setup, run, verification, diagnosis, reset
docs/scenarios/                   progressively harder runnable exercises
docs/                             mechanisms, operations, production review
compose.yaml                      self-contained local Kafka + Redis
```

## Important boundary

This sample guarantees that a command is not marked completed until Kafka acknowledges the event. It does **not** turn Kafka plus an arbitrary database write into a global exactly-once transaction. Consumers must make their side effects idempotent. The scenario notes explain the outbox and Kafka transaction choices for systems that need stronger guarantees.
