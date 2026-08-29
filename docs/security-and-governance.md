# Security and data governance

Kafka transport is a distributed data plane. Every topic may be read hours or
years after a request, by services you did not anticipate when the event was
first published.

```text
workload identity ── TLS + SASL ──> broker ── ACL ──> topic
       │                                               │
       └─ least privilege: write orders.created only   └─ retention/classification
```

## Review questions

1. Which identity does each workload use, and how are credentials rotated?
2. Is TLS enabled for every client-broker and broker-broker hop? Is hostname
   verification enabled outside controlled local development?
3. What exact topic/group permissions are required? A producer normally needs
   write to one topic; a consumer needs read on topic plus its group.
4. Does the payload contain PII, payment data, credentials, or regulated data?
   Minimize it. An event should normally hold an opaque reference, not an email
   address or full payment instrument.
5. Does retention, compaction, backup, cross-region replication, and DLT
   retention meet deletion/legal-hold policy?
6. Who may replay a topic or read a DLT, and how is that access audited?

## Common mistakes

Never put secrets in Kafka headers: headers are durable record data. Do not use
topic naming as the sole data classification control. Do not grant `*` topic or
group permissions to application principals. Encryption at rest helps protect
disks but does not replace authorization, data minimization, or auditability.
