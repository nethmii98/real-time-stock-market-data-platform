#!/usr/bin/env bash
set -euo pipefail

compose=(docker compose -f infrastructure/docker/docker-compose.yml)

make flink-build
./flink/scripts/iceberg-integration-test.sh

"${compose[@]}" up -d trino
"${compose[@]}" --profile tools build dbt
"${compose[@]}" --profile tools run --rm dbt debug
"${compose[@]}" --profile tools run --rm dbt source freshness
"${compose[@]}" --profile tools run --rm dbt build

query() {
  docker exec stock-platform-trino trino --output-format TSV --execute "$1"
}

silver_rows=$(query "SELECT count(*) FROM lakehouse.silver.stock_trades")
gold_rows=$(query "SELECT count(*) FROM lakehouse.gold.gold_stock_metrics_1m")
summary_rows=$(query "SELECT count(*) FROM lakehouse.gold.gold_symbol_summary")
duplicate_grains=$(query "
  SELECT count(*) FROM (
    SELECT symbol, window_start
    FROM lakehouse.gold.gold_stock_metrics_1m
    GROUP BY symbol, window_start
    HAVING count(*) > 1
  )")

test "$silver_rows" -gt 0
test "$gold_rows" -gt 0
test "$summary_rows" -gt 0
test "$duplicate_grains" -eq 0

echo "silver_rows=$silver_rows gold_metric_rows=$gold_rows symbol_summary_rows=$summary_rows"
echo "Iceberg to Trino to dbt Gold integration test passed."
