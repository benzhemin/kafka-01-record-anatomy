# 05 — Operations drill: diagnose from evidence

**Situation:** A deployment is ready at the load balancer but orders fail intermittently. Start by separating application readiness from a container being “up.”

## Run

```bash
scripts/diagnose.sh
curl -s http://localhost:8080/actuator/health/readiness
```

The custom health indicator requests metadata for `orders.created.v1`; this catches missing topic, bad advertised listener, auth/ACL, DNS, and broker conditions that a TCP check cannot.

Then stop Kafka temporarily (`docker compose stop kafka`), run diagnosis, and start it again (`docker compose start kafka`). Do not run a data reset. Compare the readiness response and logs before/after.

**Decision drill:** If only one partition has increasing lag, why may adding ten consumers accomplish nothing? Name the evidence needed before changing the partition count.
