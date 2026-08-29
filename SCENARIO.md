# Scenario 01 — Record anatomy

**Use case:** checkout emits an immutable `OrderCreatedEvent`; inventory reacts asynchronously.

```text
HTTP command → key=orderId → topic / partition / offset → inventory consumer
```

Run `scripts/preflight.sh`, `scripts/setup.sh`, `scripts/run-app.sh`, then
`scripts/verify.sh`. Expected: one HTTP `eventId` appears unchanged in
`orders.created.v1`. Inspect `scripts/diagnose.sh` for three partitions. Decide
which field must be the key and why an offset is not a globally unique event ID.

Read `docs/scenarios/01-record-anatomy.md` and `docs/kafka-foundations.md`.
