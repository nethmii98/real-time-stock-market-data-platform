#!/usr/bin/env bash
set -euo pipefail

compose=(docker compose -f infrastructure/docker/docker-compose.yml)
event_id="spark-backfill-aapl-20260810"

make iceberg-integration-test
make spark-test
"${compose[@]}" up -d trino

query() {
  docker exec stock-platform-trino trino --output-format TSV --execute "$1"
}

before=$(query "SELECT count(*) FROM lakehouse.silver.stock_trades WHERE event_id = '$event_id'")

make spark-backfill INPUT=/opt/spark/fixtures/backfill-trades.jsonl
make spark-backfill INPUT=/opt/spark/fixtures/backfill-trades.jsonl
make spark-reconcile
"${compose[@]}" --profile tools run --rm spark \
  /opt/spark/jobs/maintenance.py --table silver.stock_trades --skip-expire

after_silver=$(query "SELECT count(*) FROM lakehouse.silver.stock_trades WHERE event_id = '$event_id'")
after_bronze=$(query "SELECT count(*) FROM lakehouse.bronze.stock_trades WHERE event_id = '$event_id'")

test "$after_silver" -eq 1
test "$after_bronze" -eq 1
test "$before" -le 1

echo "before=$before after_silver=$after_silver after_bronze=$after_bronze"
echo "Spark backfill, reconciliation, and maintenance integration test passed."
