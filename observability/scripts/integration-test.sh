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
curl -fsS http://localhost:9090/-/ready >/dev/null
curl -fsS http://localhost:3000/api/health | grep -Eq '"database"[[:space:]]*:[[:space:]]*"ok"'
curl -fsS http://localhost:9090/api/v1/rules | grep -q KafkaConsumerLagHigh
curl -fsS http://localhost:9090/api/v1/targets | grep -q kafka-exporter:9308
curl -fsS --get --data-urlencode 'query=up{job="trino"} == 1' \
  http://localhost:9090/api/v1/query | grep -q '"metric"'
curl -fsS -u "${GRAFANA_ADMIN_USER:-admin}:${GRAFANA_ADMIN_PASSWORD:-admin}" \
  http://localhost:3000/api/search | grep -q 'Stock Platform Overview'

echo "Prometheus, alert rules, exporters, and provisioned Grafana dashboard passed."
