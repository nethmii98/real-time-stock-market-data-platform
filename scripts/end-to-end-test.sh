#!/usr/bin/env bash
set -euo pipefail

docker compose -f infrastructure/docker/docker-compose.yml config --quiet
make flink-integration-test
make iceberg-integration-test
make analytics-integration-test
make airflow-integration-test
make observability-test
make superset-test

echo "All implemented vertical slices passed end-to-end verification."

