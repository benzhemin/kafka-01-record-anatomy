# Production review checklist

Use this before calling a Kafka integration production-ready.

- [ ] Topic name, purpose, owner, data classification, retention, partitions, replication factor, minimum ISR, and cleanup policy are recorded.
- [ ] The key matches the required ordering scope; partition count and expected throughput were capacity-tested, including hot-key behavior.
- [ ] Event schema has an owner, compatibility rule, examples, and a deprecation process. Never repurpose a field's meaning.
- [ ] Producers set explicit acknowledgement, timeout, retry, compression, and idempotence policy. Failure handling is observable.
- [ ] Consumers are idempotent for every external side effect; offset commits occur only after durable processing.
- [ ] Retry categories, delay, maximum attempts, DLT owner, alert, retention, and replay runbook are agreed.
- [ ] Authentication, TLS, authorization, secrets rotation, audit requirements, and PII handling are reviewed.
- [ ] Dashboards cover produce/consume rate, consumer lag per partition, failed sends, retries, DLT rate, under-replicated partitions, ISR changes, disk, and request latency. Alerts are tied to a user-impacting SLO.
- [ ] Broker and application failure drills were performed: broker unavailable, consumer crash mid-effect, schema-incompatible producer, hot partition, and downstream outage.
- [ ] Disaster recovery states RPO/RTO, replication/backup approach, restore test, and the consequences of replaying retained records.
