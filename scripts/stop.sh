#!/usr/bin/env bash
# Stops lab containers but retains Kafka/Redis volumes so evidence survives a restart.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
compose down
