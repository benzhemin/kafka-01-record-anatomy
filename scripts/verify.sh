#!/usr/bin/env bash
# Fast smoke test: infrastructure -> application readiness -> command -> Kafka evidence.
# It proves a broker round-trip, not a business-level exactly-once guarantee.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
require_command curl
"$REPO_ROOT/scripts/setup.sh"
wait_for "application readiness" "curl --fail --silent http://localhost:8080/actuator/health/readiness" 45

key="verify-$(date +%s)"
response="$("$REPO_ROOT/scripts/send-order.sh" "$key")"
printf 'HTTP response: %s\n' "$response"
event_id="$(printf '%s' "$response" | sed -nE 's/.*"eventId":"([^"]+)".*/\1/p')"
[[ -n "$event_id" ]] || die "Could not read eventId from HTTP response."

printf 'Kafka record: '
# ConsoleConsumer reports a timeout on stderr after its bounded read; that is
# expected here, so preserve record output while hiding only that diagnostic.
{ kafka --bootstrap-server kafka:29092 --topic orders.created.v1 --from-beginning --timeout-ms 10000 --max-messages 1000 2>/dev/null || true; } \
  | grep -m1 "$event_id"
printf 'PASS: HTTP command was acknowledged and its event is visible in Kafka.\n'
