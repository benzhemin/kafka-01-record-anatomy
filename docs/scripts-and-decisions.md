# Scripts and decisions

Every command in `scripts/` has a bounded responsibility. Use the smallest
script that produces the evidence needed for the next decision; this avoids
turning troubleshooting into destructive guesswork.

```text
preflight → setup → run app → send / verify
                         │
                         ├─ unexpected result → diagnose → choose a branch
                         └─ intentional failure → DLT lab → classify / recover
```

| Script | Changes state? | Why it exists | What to check | Decision it supports |
| --- | --- | --- | --- | --- |
| `preflight.sh` | No | Separate local CLI/daemon failure from Kafka failure. | Docker daemon, Compose v2, curl. | Fix workstation prerequisites before inspecting Kafka. |
| `setup.sh` | Starts Compose services | Start Kafka/Redis and wait for usable metadata, not just a running container. | Kafka metadata; Redis PING. | Proceed only when clients can really connect. |
| `run-app.sh` | Runs app | Start the normal local profile; uses Docker if host Gradle is absent. | App readiness and topic creation. | Begin normal scenarios. |
| `send-order.sh` | Sends HTTP command | Produce one command with explicit idempotency key. | HTTP body/status and eventual consumer log. | Explore records, keys, partitions, and command retry. |
| `verify.sh` | Sends one command | Prove HTTP acknowledgement and the same `eventId` in Kafka. | Event ID matches both boundaries. | Distinguish accepted command from observed durable record. |
| `verify-idempotency.sh` | Sends same command twice | Prove client retry returns the same command result. | Equal event IDs. | Validate HTTP idempotency—not consumer exactly-once. |
| `diagnose.sh [group]` | No | Collect compact incident evidence. | Compose state, metadata, group offsets/lag, DLT, logs, readiness. | Choose metadata, capacity, DLT, or app-health branch. |
| `inspect-record.sh <topic> <partition> <offset>` | No | Read one known stored record without moving a business group. | Key, headers, timestamp, partition, offset, redacted value. | Prove exact Kafka storage before investigating consumer effect. |
| `run-dlt-lab.sh` | Runs isolated app | Reproducibly inject a deterministic consumer failure. | Isolated group name and listener logs. | Learn bounded retry and DLT without competing normal consumers. |
| `run-dlt-case.sh` | Sends poison command | Wait through retries then print DLT/group evidence. | Record in DLT and group progress. | Classify/recover poison record safely. |
| `review-production.sh` | No (except setup services) | Begin the advanced design review from observable topic facts. | Local partition/replica evidence and listed design choices. | Translate a learning topology into explicit production requirements. |
| `test.sh` | Builds image | Run clean test/package stage with host Gradle or Docker. | Successful image build. | Gate code changes before a lab run. |
| `stop.sh` | Stops services | Pause lab while retaining evidence. | Containers stopped; data remains. | Resume investigation later. |
| `reset-lab.sh` | **Destructive lab reset** | Remove this Compose stack’s data after a scenario needs a clean slate. | Confirm no evidence is still needed. | Start a new exercise from empty offsets/idempotency state. |

## Diagnosis decision tree

```text
scripts/diagnose.sh
    │
    ├─ metadata fails / readiness DOWN
    │    └─ inspect advertised listener, DNS, TLS/SASL, ACL, topic lifecycle
    │
    ├─ topic healthy, lag grows
    │    ├─ one partition → hot key / ordered lane / slow record
    │    └─ all partitions → consumer capacity or downstream dependency
    │
    ├─ DLT has records
    │    └─ preserve evidence → classify transient vs deterministic → fix → controlled replay
    │
    └─ same command gives different event ID
         └─ inspect client/key/body, TTL, Redis ownership, and publish completion window
```

`reset-lab.sh` is intentionally absent from this tree. Resetting is never
diagnosis: it removes the very offsets, DLT records, and idempotency state needed
to explain what happened.
