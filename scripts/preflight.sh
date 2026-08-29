#!/usr/bin/env bash
# Read-only prerequisite check. Run this before the first lab session when a
# setup fails; it separates a local tool/daemon problem from a Kafka problem.
set -euo pipefail
source "$(dirname "$0")/lib.sh"

require_command docker
require_command curl
docker compose version >/dev/null || die "Docker Compose v2 is required."
docker info >/dev/null || die "Docker Desktop/daemon is not reachable. Start it and retry."

if docker ps --format '{{.Names}}' | grep -qx kafka-order-workflow; then
  printf 'Kafka container exists; scripts/setup.sh will verify metadata next.\n'
else
  printf 'Kafka container is not running yet; scripts/setup.sh will create it.\n'
fi
printf 'PASS: Docker, Compose, and curl are available.\n'
