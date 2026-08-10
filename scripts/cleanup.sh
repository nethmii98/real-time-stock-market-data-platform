#!/usr/bin/env bash
set -euo pipefail

compose=(docker compose -f infrastructure/docker/docker-compose.yml --profile tools --profile orchestration --profile observability --profile analytics-dashboard)

if [[ "${1:-}" == "--volumes" ]]; then
  if [[ "${CONFIRM_DELETE_VOLUMES:-}" != "yes" ]]; then
    echo "Refusing to delete persistent volumes. Set CONFIRM_DELETE_VOLUMES=yes." >&2
    exit 1
  fi
  "${compose[@]}" down --volumes --remove-orphans
  echo "Stopped containers and permanently removed local platform volumes."
else
  "${compose[@]}" down --remove-orphans
  echo "Stopped containers; named volumes and their data were preserved."
fi

