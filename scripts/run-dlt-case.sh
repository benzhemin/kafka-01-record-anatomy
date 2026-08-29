#!/usr/bin/env bash
# Requires run-dlt-lab.sh in another terminal. Sends one deterministic poison event,
# waits through the configured 1s/2s/4s retries, then shows the DLT evidence.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
poison_customer="${1:-poison-customer}"
"$REPO_ROOT/scripts/send-order.sh" "poison-$(date +%s)" "$poison_customer" 13.37
printf 'Waiting 10 seconds for bounded retry and DLT publication...\n'
sleep 10
"$REPO_ROOT/scripts/diagnose.sh" inventory-dlt-lab
