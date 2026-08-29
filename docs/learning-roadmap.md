# Six-week Kafka mastery roadmap

Move only when you can produce the evidence in the “exit artifact” column. The
point is not calendar speed; it is being able to make and defend a decision
under failure conditions.

| Stage | Focus | Run/read | Exit artifact |
| --- | --- | --- | --- |
| Week 1 | Log model and groups | Scenarios 01–02; foundations | Explain a real order key choice and its throughput limit with a partition diagram. |
| Week 2 | Delivery boundaries | Scenario 03; delivery semantics | Failure-window table for HTTP → DB/Redis → Kafka → consumer effect. |
| Week 3 | Recovery | Scenario 04; operations | DLT run output plus a safe replay plan with owner and idempotency proof. |
| Week 4 | Production interfaces | Contracts; topology patterns | Versioned event proposal reviewed for semantic compatibility and outbox need. |
| Week 5 | Operations | Scenario 05; observability; capacity | Incident report diagnosing lag by partition and a load-test hypothesis. |
| Week 6 | Platform design | Scenario 06; security; DR | One-page marketplace design reviewed against production and mastery checklists. |

## Weekly loop

```text
read mechanism → run scenario → alter one controlled variable → observe evidence
       │                                                          │
       └──── write the decision, failure mode, and rollback ─────┘
```

For example, do not merely read “partition ordering.” State the aggregate key,
send several records, inspect the group, explain why more consumers cannot split
one partition, then write the tradeoff if that key becomes hot.

## Interview / design-review prompts

At the end of each stage, answer without reaching for a property name first:

1. What business invariant requires ordering, and what is its smallest key?
2. Where can this workflow duplicate, lose acknowledgement, or repeat an effect?
3. Which state change is authoritative, and what transaction boundary contains it?
4. What metric would distinguish a hot partition from a general consumer outage?
5. Who owns the DLT, retention policy, schema, and recovery decision?
6. What specific security and RPO/RTO requirements change the topology?

An answer earns confidence only when it names the assumption, mechanism,
remaining failure mode, and evidence to collect.
