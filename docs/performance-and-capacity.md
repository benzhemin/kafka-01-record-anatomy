# Performance and capacity: test the constraint that actually binds

Capacity is a system property, not a partition-count guess.

```text
arrival rate ──> partitions ──> consumer CPU / downstream I/O ──> lag
                     │                    │
                     │                    └─ slow side effect can dominate
                     └─ one hot key cannot be parallelized within ordering scope
```

## Back-of-the-envelope model

For one consumer partition, sustainable record rate is approximately
`1 / average end-to-end processing seconds`, constrained by CPU, polling,
serialization, and downstream calls. A group can scale active processing only
to its partition count. If a single aggregate key supplies 40% of traffic, that
one partition must sustain 40% of the total load regardless of the number of
other partitions.

Benchmark with representative key skew, payload size, retention, compression,
failure/retry behavior, and downstream latency. A synthetic uniform-key test
often hides the production hot-key problem.

## Tuning is a hypothesis, not a ritual

| Symptom | Likely constraint | Evidence before change |
| --- | --- | --- |
| Lag isolated to one partition | Hot key or ordered aggregate | Partition-level traffic and key distribution. |
| Lag everywhere, CPU low | Slow downstream / blocking I/O | Processing span latency and dependency saturation. |
| Producer latency spikes | Broker, ISR, quota, large records | Request error class, broker metrics, record sizes. |
| Frequent rebalances | Churn or `max.poll.interval` breach | Member lifecycle and processing duration. |
| Disk pressure | Retention/replication/traffic mismatch | Topic bytes by retention policy and growth forecast. |

Increase partitions only with an explicit migration discussion: new records may
map differently, so events for the same key around the change can cross the old
and new mapping boundary. If strict per-key ordering through the change matters,
plan a versioned topic or controlled producer transition.
