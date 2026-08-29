# Event contracts: evolve an interface, not a Java class

An event becomes a public interface once another service stores, replays, or
acts on it. The producer and every historical consumer cannot be deployed as one
atomic unit, so compatibility is a release property.

```text
producer v1 ──────> topic ──────> consumer v1
     │                                 ▲
     └──── producer v2, additive ──────┘  safe during rolling deployment

producer v2 removes/renames a required field ──X──> consumer v1
```

## Contract rules for this lab

`OrderCreatedEvent` has an immutable event identity (`eventId`), aggregate
identity (`orderId`), occurrence time, and business data. Treat these rules as
part of the schema:

1. Add optional fields with a documented default; do not rename or change the
   meaning/type of an existing field.
2. Preserve the event name and topic version while compatibility holds. Make a
   new topic/contract version for a breaking semantic change.
3. Reject unknown producer versions only when the consumer cannot safely ignore
   them. Be especially cautious with money, time zones, enum values, and null.
4. Put a correlation/trace ID in headers, but never put required business state
   only in headers: retention, replay, and non-Java consumers must still work.
5. Prefer Avro, Protobuf, or JSON Schema plus a registry for multi-team systems;
   enforce backward/forward compatibility in CI before deployment.

## Review exercise

Product needs `currency` and later changes `totalAmount` from an order total to
the amount currently due. Adding `currency` with a defined default may be
compatible. Reinterpreting `totalAmount` is not—even though JSON parsing still
works. Publish a new field (`amountDue`) or a new event version and migrate
consumers deliberately.

```text
bad:  totalAmount = 49.90  (meaning silently changed)
good: totalAmount = 49.90, amountDue = 12.50, currency = "USD"
```
