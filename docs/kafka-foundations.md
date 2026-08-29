# Kafka foundations: the model to reason from

Kafka is a durable, partitioned commit log. A topic is not a queue; a consumer group makes it queue-like by assigning each partition to at most one member of that group.

```text
topic: orders.created.v1
P0: [offset 0] [offset 1] [offset 2]  ── assigned to consumer A
P1: [offset 0] [offset 1]             ── assigned to consumer B
P2: [offset 0]                        ── assigned to consumer C

inventory-service group commits: P0=3, P1=2, P2=1
billing-service group commits:   P0=0, P1=0, P2=0  (independent replay point)
```

## The five facts on every record

| Field | Meaning | Senior-level implication |
| --- | --- | --- |
| Topic | Named stream and retention policy | Name is an interface boundary, not an implementation detail. |
| Partition | One ordered append log | Kafka only orders records within this lane. |
| Offset | Position in one partition | An offset is not a global event sequence. |
| Key | Input to partition selection | Choose the aggregate whose mutations must not overtake each other. |
| Value + headers | Payload and metadata | Evolve deliberately; headers carry tracing/type metadata, not hidden business state. |

For the order flow, `orderId` is the key. All events for the same order choose the same partition and preserve their relative append order. A random key would increase distribution but destroy that business ordering. A `customerId` key would serialize all of one customer's orders; that may be a conscious tradeoff.

## Capacity and ordering tradeoff

One active consumer reads one partition at a time. Therefore a group with ten instances reading three partitions has at most three busy instances. Increase partitions only after deciding that the ordering scope can tolerate it—changing partition count changes key-to-partition mapping for future records.

```text
key ──hash──> partition ──append──> ordered offsets ──> one group member
                                    ^
                     no ordering promise across this boundary
```

`auto.offset.reset=earliest` only applies when a group has no valid committed offset (new group or expired offsets). It does not rewind an existing group. Replay means deliberately using a new group or resetting offsets with a reviewed plan, because replay re-executes side effects unless consumers are idempotent.
