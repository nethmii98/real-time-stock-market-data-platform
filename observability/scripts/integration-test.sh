#!/usr/bin/env bash
set -euo pipefail

compose=(docker compose -f infrastructure/docker/docker-compose.yml --profile observability)
docker compose -f infrastructure/docker/docker-compose.yml config --quiet
"${compose[@]}" up -d kafka-exporter airflow-statsd-exporter data-freshness-exporter prometheus grafana
"${compose[@]}" restart prometheus

for _ in $(seq 1 30); do
  curl -fsS http://localhost:9090/-/ready >/dev/null 2>&1 && \
    curl -fsS http://localhost:3000/api/health >/dev/null 2>&1 && break
  sleep 5
done

sleep 20
assert_contains() {
  local name=$1 pattern=$2
  shift 2
  if ! "$@" | grep -Eq "$pattern"; then
    echo "Observability assertion failed: $name" >&2
    exit 1
  fi
}

curl -fsS http://localhost:9090/-/ready >/dev/null
assert_contains "Grafana database health" '"database"[[:space:]]*:[[:space:]]*"ok"' \
  curl -fsS http://localhost:3000/api/health
assert_contains "Prometheus alert rules" 'KafkaConsumerLagHigh' \
  curl -fsS http://localhost:9090/api/v1/rules
assert_contains "Kafka exporter target" 'kafka-exporter:9308' \
  curl -fsS http://localhost:9090/api/v1/targets
assert_contains "Trino scrape" '"metric"' curl -fsS --get \
  --data-urlencode 'query=up{job="trino"} == 1' http://localhost:9090/api/v1/query
assert_contains "Grafana dashboard" 'Stock Platform Overview' curl -fsS \
  -u "${GRAFANA_ADMIN_USER:-admin}:${GRAFANA_ADMIN_PASSWORD:-admin}" \
  'http://localhost:3000/api/search?type=dash-db'

echo "Prometheus, alert rules, exporters, and provisioned Grafana dashboard passed."
