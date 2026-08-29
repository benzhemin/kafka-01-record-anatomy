# 02 — Order and consumer groups: find the parallelism limit

**Situation:** Inventory scales from one process to multiple instances. The business requires all transitions for an order to stay in sequence.

## Run

```bash
scripts/send-order.sh order-group-0001 customer-42 10.00
scripts/send-order.sh order-group-0002 customer-42 20.00
scripts/diagnose.sh
```

Inspect the `inventory-service` group in the diagnosis output. There are three partitions, so at most three active consumer instances in that group. Instances above that count are idle. A different group, such as billing, receives its own full copy of the topic.

```text
same group:     P0 → inventory A       different group: P0 → billing A
                P1 → inventory B                         P1 → billing B
                P2 → inventory C                         P2 → billing C
```

**Decision drill:** The customer asks for “orders displayed in the exact sequence they were submitted.” Can Kafka give that with many partitions? State the required ordering key and the throughput cost.
