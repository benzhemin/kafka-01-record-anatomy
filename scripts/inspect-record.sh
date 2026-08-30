#!/usr/bin/env bash
# Read exactly one known Kafka record by topic, partition, and offset. This is
# intentionally non-mutating: auto-commit is disabled so incident inspection
# cannot advance a business consumer group's progress.
set -euo pipefail
source "$(dirname "$0")/lib.sh"

topic="${1:-}"
partition="${2:-}"
offset="${3:-}"
[[ -n "$topic" && -n "$partition" && -n "$offset" ]] || die \
  "Usage: scripts/inspect-record.sh <topic> <partition> <offset>"
[[ "$partition" =~ ^[0-9]+$ && "$offset" =~ ^[0-9]+$ ]] || die \
  "partition and offset must be non-negative integers."

docker exec "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server kafka:29092 --topic "$topic" --partition "$partition" --offset "$offset" \
  --max-messages 1 --consumer-property enable.auto.commit=false \
  --property print.key=true --property print.partition=true --property print.offset=true \
  --property print.headers=true --property print.timestamp=true
