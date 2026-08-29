# Senior Kafka mastery checklist

The repository is a practice environment; this checklist states evidence that
you can produce before calling yourself production-ready.

```text
learn mechanism → run scenario → explain failure window → make design decision
       ↑                                                     │
       └────────────── incident drill / review evidence ────┘
```

- [ ] Explain topic, partition, offset, key, retention, consumer group, and
  rebalance using scenario 1–2 evidence.
- [ ] Demonstrate the difference between producer idempotence, HTTP command
  idempotency, consumer-side idempotency, and Kafka transactions.
- [ ] Run the normal verification and DLT drill; explain why DLT is an
  observable recovery queue, not a success outcome.
- [ ] Design an outbox/inbox boundary for a database + Kafka workflow, naming
  every remaining duplicate and loss window.
- [ ] Review an event change for schema and semantic compatibility; describe
  rollout/rollback and retained-data consequences.
- [ ] Diagnose lag by partition and distinguish key skew, consumer capacity,
  rebalance churn, and downstream saturation from metrics/logs.
- [ ] Specify TLS/SASL/ACL/data-classification rules for a new consuming service.
- [ ] Capacity-test a real key distribution; justify partitions, replication,
  minimum ISR, retention, and cost.
- [ ] Lead a recovery drill with RPO/RTO evidence, replay safeguards, and a
  documented decision log.

If an answer is “set this property,” keep asking: *what failure does it change,
what evidence would show it worked, and what guarantee does it still not make?*
