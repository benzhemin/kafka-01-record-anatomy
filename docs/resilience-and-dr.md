# Resilience and disaster recovery

Start with a business statement: “Orders accepted during a regional failure may
lose at most X minutes of events (RPO) and service resumes within Y minutes
(RTO).” Kafka configuration follows that statement; it cannot replace it.

```text
producer ── acks=all ──> leader ── replicate ──> ISR followers
                              │
                    min.insync.replicas gates durable acknowledgement

region A cluster ── replicate/backup ──> region B recovery cluster
      RPO is determined by replication lag and last recoverable checkpoint
```

## Failure decisions

| Failure | Safe response | Dangerous shortcut |
| --- | --- | --- |
| One broker fails | Let replicas elect; investigate ISR and capacity | Lowering min ISR permanently to “restore availability.” |
| Consumer deployment fails | Roll back or stop the group; offsets retain position | Resetting offsets before identifying side effects. |
| Bad event deployed | Stop/fence producer, fix contract, classify records | Deleting the topic or silently skipping all failures. |
| Region loss | Activate tested recovery plan, reconcile RPO gap | Assuming replicated bytes prove applications are consistent. |

## Drill acceptance criteria

For each critical topic, rehearse broker loss, consumer crash after side effect,
schema incompatibility, DLT replay, and recovery into a clean environment.
Record elapsed time, lost/replayed records, duplicate prevention evidence, and
the human decisions required. A restore nobody has tested is an assumption, not
a recovery plan.
