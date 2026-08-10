#!/usr/bin/env bash
set -euo pipefail

compose=(docker compose -f infrastructure/docker/docker-compose.yml --profile orchestration)

docker compose -f infrastructure/docker/docker-compose.yml config --quiet
make airflow-up

for _ in $(seq 1 30); do
  if curl -fsS http://localhost:8083/api/v2/monitor/health >/dev/null; then
    break
  fi
  sleep 5
done
curl -fsS http://localhost:8083/api/v2/monitor/health >/dev/null

"${compose[@]}" run --rm --no-deps airflow-worker \
  python -m unittest discover -s /opt/airflow/tests -v
docker exec stock-platform-airflow-scheduler airflow dags list-import-errors
docker exec stock-platform-airflow-scheduler airflow dags list | grep -q historical_stock_backfill
docker exec stock-platform-airflow-scheduler airflow dags list | grep -q iceberg_table_maintenance
docker exec stock-platform-airflow-scheduler airflow dags list | grep -q dbt_analytics_refresh

echo "Airflow services, DAG imports, topology tests, and scheduler discovery passed."
