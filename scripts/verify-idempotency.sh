#!/usr/bin/env bash
# Proves the HTTP idempotency boundary: a client retry gets the original event,
# not a second Kafka command. This is distinct from consumer side event dedupe.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
require_command curl
wait_for "application readiness" "curl --fail --silent http://localhost:8080/actuator/health/readiness" 20

key="replay-$(date +%s)"
first="$("$REPO_ROOT/scripts/send-order.sh" "$key" customer-replay 19.95)"
second="$("$REPO_ROOT/scripts/send-order.sh" "$key" customer-replay 19.95)"
first_id="$(printf '%s' "$first" | sed -nE 's/.*"eventId":"([^"]+)".*/\1/p')"
second_id="$(printf '%s' "$second" | sed -nE 's/.*"eventId":"([^"]+)".*/\1/p')"
[[ -n "$first_id" && "$first_id" == "$second_id" ]] || die "Replay returned a different event ID."
printf 'PASS: retry returned the original eventId=%s\n' "$first_id"
