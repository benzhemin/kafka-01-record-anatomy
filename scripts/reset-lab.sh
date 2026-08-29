#!/usr/bin/env bash
# Destructive only for this lab's named compose resources: removes local Kafka/Redis data.
# Use when repeating a scenario needs empty offsets and idempotency keys.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
compose down --volumes --remove-orphans
printf 'Local lab data removed. Run scripts/setup.sh to start fresh.\n'
