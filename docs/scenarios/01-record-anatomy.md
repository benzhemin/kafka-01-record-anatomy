# 01 — Record anatomy: publish, inspect, explain

**Situation:** Checkout accepts a simple order. Inventory needs a durable fact, not a synchronous HTTP dependency.

## Run

```bash
scripts/setup.sh
scripts/run-app.sh
# another terminal
scripts/send-order.sh anatomy-0001 customer-42 49.90
scripts/diagnose.sh
```

**Observe:** the HTTP response has `eventId`, `orderId`, and `occurredAt`; topic metadata reports three partitions; the application logs the inventory action.

**Explain before proceeding:** Which fields identify the event versus the business aggregate? Why is the Kafka key `orderId`, and why is offset not an event identifier?

**Change safely:** send three distinct keys. Their partition may differ. Never infer a cross-partition ordering from the order of console output.
