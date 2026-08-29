# Observability: prove the system is healthy from the user’s perspective

Kafka dashboards are useful only when a person can decide what to do next.
Measure the full path: command acceptance, producer acknowledgement, consumer
progress, side-effect success, and recovery queue health.

```text
POST latency/error ─┐
producer send/error ├── command accepted but event absent? ──> producer/broker path
topic bytes/records ┤
consumer lag        ├── event present but effect delayed? ───> consumer/downstream path
DLT rate            ┘
```

## Minimal production dashboard

| Signal | Break down by | What it answers | First decision |
| --- | --- | --- | --- |
| Produce rate, latency, errors | topic, producer, error class | Can the command become a record? | Check broker reachability, ISR, quota, timeout. |
| Consumer lag | group, topic, **partition** | Is work waiting, and where? | Distinguish hot partition from broad capacity loss. |
| Consume rate / processing latency | group, instance, dependency | Is a consumer slow or stopped? | Scale only up to partitions; inspect downstream. |
| Rebalances / assigned partitions | group | Is deployment churn interrupting work? | Look for crashes, autoscaling churn, long polls. |
| DLT rate and age | source topic, failure type | Are records being intentionally isolated? | Alert owner; classify and fix/replay. |
| Under-replicated partitions / ISR | broker, topic | Is acknowledged durability at risk? | Restore brokers/capacity before relaxing policy. |

## Correlation and cardinality

Include `eventId`, `orderId`, topic, partition, offset, consumer group, and
trace/correlation ID in structured logs. Use order/event IDs for logs and traces,
not high-cardinality metric labels; metrics labels should stay bounded (topic,
group, error class). This keeps monitoring queryable during an incident.

`/actuator/health/readiness` in this lab validates topic metadata. In production,
combine it with a clear policy: readiness may fail fast for a required stream,
while liveness should avoid restart loops caused by a remote broker outage.
