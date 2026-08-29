#!/usr/bin/env bash
# Shared guardrails for every lab command. Source this file; do not run it directly.
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_FILE="$REPO_ROOT/compose.yaml"
KAFKA_CONTAINER="kafka-order-workflow"

die() { printf 'ERROR: %s\n' "$*" >&2; exit 1; }

require_command() { command -v "$1" >/dev/null 2>&1 || die "Required command not found: $1"; }

compose() {
  docker compose -f "$COMPOSE_FILE" "$@"
}

kafka() {
  docker exec "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-console-consumer.sh "$@"
}

wait_for() {
  local label="$1" command="$2" attempts="${3:-30}" i
  for ((i = 1; i <= attempts; i++)); do
    if eval "$command" >/dev/null 2>&1; then
      printf 'Ready: %s\n' "$label"
      return 0
    fi
    sleep 2
  done
  die "Timed out waiting for $label. Run scripts/diagnose.sh."
}
