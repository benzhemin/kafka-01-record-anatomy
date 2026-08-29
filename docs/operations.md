# Operations runbook

Start with evidence, then choose the branch. Do not reset offsets or delete topics as a first reaction.

```text
symptom
  │
  ├─ readiness DOWN? ──> inspect metadata, DNS/listeners, TLS/SASL, ACL/topic
  ├─ lag growing? ─────> inspect partition assignment, throughput, slow dependency
  ├─ DLT growing? ─────> classify deterministic vs transient; fix then replay safely
  └─ duplicate effect? ─> inspect idempotency key/eventId and commit/side-effect order
```

`scripts/diagnose.sh` prints container state, topic metadata, group progress, DLT samples, logs, and application readiness. It is intentionally read-only.

| Evidence | Interpretation | First safe decision |
| --- | --- | --- |
| No partitions / metadata error | Listener, DNS, auth, ACL, or topic lifecycle problem | Compare bootstrap address with the client's network; inspect admin permissions. |
| Group has lag on one partition | Key skew or one slow partition | Find the key distribution and slow call; more consumers cannot parallelize one partition. |
| Lag on all partitions | Consumer capacity or downstream bottleneck | Scale within partition count; cap/timeout dependency calls. |
| DLT record repeats a schema/business error | Deterministic poison message | Fix producer/consumer contract, then replay with an idempotent path. |
| HTTP retry has a new event ID | Idempotency key changed/expired or completion window exposed | Trace Redis record, request fingerprint, and producer outcome. |

## Local versus production ownership

The `local` profile creates topics so each lab is runnable. The `prod` profile does not: platform automation must provision topics, ACLs, retention, replication, and monitoring before workload deployment. Readiness checks topic metadata because a listening TCP socket cannot prove the service can use its required stream.
