#!/usr/bin/env bash
# Sends a command with a stable idempotency key. Re-run this exact command to observe replay.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
require_command curl
key="${1:-order-demo-0001}"
customer="${2:-customer-42}"
amount="${3:-49.90}"

curl --fail-with-body --silent --show-error \
  -X POST http://localhost:8080/orders \
  -H 'Content-Type: application/json' \
  -H 'X-Client-Id: lab-client' \
  -H "Idempotency-Key: $key" \
  -d "{\"customerId\":\"$customer\",\"totalAmount\":$amount}"
printf '\n'
