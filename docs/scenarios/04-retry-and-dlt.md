# 04 — Retry and DLT: isolate poison without losing it

**Situation:** Inventory occasionally times out; a malformed event is deterministic and will never succeed unchanged.

The listener has a bounded exponential retry (1s, 2s, 4s), then a `DeadLetterPublishingRecoverer` publishes the original record to `orders.created.v1.DLT`, preserving the source partition mapping. The lab provides a narrowly scoped `poison-customer` switch and an isolated `inventory-dlt-lab` consumer group, so this is runnable without editing code or competing with normal service members.

```text
source record → attempt 1 → attempt 2 → attempt 3 → attempt 4
                                                    │
                                                    ▼
                                         orders.created.v1.DLT
                                                    │
                                              alert + classify
                                                    │
                                  fix contract/data → controlled idempotent replay
```

Run in two terminals:

```bash
# terminal A: normal app must be stopped first
scripts/run-dlt-lab.sh poison-customer
# terminal B
scripts/run-dlt-case.sh poison-customer
```

The case waits through the retry window then calls diagnosis to inspect up to ten DLT records. Stop the lab container and restart `scripts/run-app.sh` afterwards. Do not blindly republish a DLT: determine whether the original side effect happened before the failure and prove the consumer's `eventId` dedupe behavior.

**Decision drill:** List three transient failures worth retrying and three deterministic failures that should be sent to DLT quickly.
