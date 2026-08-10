#!/usr/bin/env bash
set -euo pipefail

checks=(
  "Kafka UI|http://localhost:8080/actuator/health"
  "Flink|http://localhost:8081/overview"
  "MinIO|http://localhost:9000/minio/health/live"
  "Iceberg REST|http://localhost:8181/v1/config"
  "Trino|http://localhost:8082/v1/info"
  "Airflow|http://localhost:8083/api/v2/monitor/health"
  "Prometheus|http://localhost:9090/-/ready"
  "Grafana|http://localhost:3000/api/health"
  "Superset|http://localhost:8088/health"
)

failed=0
for check in "${checks[@]}"; do
  name=${check%%|*}
  url=${check#*|}
  if curl -fsS --max-time 5 "$url" >/dev/null; then
    printf 'OK   %s\n' "$name"
  else
    printf 'FAIL %s (%s)\n' "$name" "$url"
    failed=1
  fi
done
exit "$failed"

