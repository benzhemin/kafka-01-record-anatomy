# 06 — Production design review: marketplace checkout

**Situation:** A marketplace processes 5,000 order commands per second. Inventory, billing, fulfillment, analytics, and email react independently. An order must not be charged twice; customer email is PII; a regional broker outage has a 15-minute RTO.

Start the review with `scripts/review-production.sh`. It prints current local
topic evidence without mutating it, then directs the decisions that must be
documented for the marketplace design.

Produce a one-page design using this repository as the executable nucleus:

```text
checkout DB transaction
  ├─ order state
  └─ outbox(order-created.v1) → idempotent relay → Kafka
                                                ├─ inventory (inbox/eventId)
                                                ├─ billing   (idempotency at gateway)
                                                ├─ fulfillment
                                                └─ analytics (separate retention/access)
```

Your review must answer:

1. What is the key and explicit ordering guarantee for every topic?
2. Which schema compatibility rule prevents breaking existing consumers?
3. Where is each idempotency boundary, and which side effects cannot be made atomic?
4. What are partitions, replication factor, `min.insync.replicas`, retention, and cleanup policies—and why?
5. Which DLTs exist, who owns them, and how is replay controlled?
6. Which TLS/SASL/ACL rules limit each service, and how is PII minimized or encrypted?
7. Which metrics and alerts prove the SLO, and what is the RPO/RTO recovery test?

Use [the production checklist](../production-checklist.md) to grade the design. A senior answer states assumptions, failure modes, tradeoffs, and the evidence required—not only configuration names.
