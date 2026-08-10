#!/usr/bin/env bash
set -euo pipefail

docker compose -f infrastructure/docker/docker-compose.yml config --quiet
make superset-up
make dbt-build
make superset-bootstrap

curl -fsS http://localhost:8088/health | grep -q OK

dashboard_count=$(docker exec stock-platform-superset-postgres \
  psql -U superset -d superset -Atc \
  "SELECT count(*) FROM dashboards WHERE dashboard_title = 'Stock Market Analytics'")
chart_count=$(docker exec stock-platform-superset-postgres \
  psql -U superset -d superset -Atc \
  "SELECT count(*) FROM slices WHERE slice_name IN ('Total Trades','Volume by Symbol','Price and VWAP by Minute','Symbol Summary')")
gold_rows=$(docker exec stock-platform-trino trino --output-format TSV \
  --execute "SELECT count(*) FROM lakehouse.gold.gold_symbol_summary")

test "$dashboard_count" = "1"
test "$chart_count" = "4"
test "$gold_rows" -gt 0

echo "Superset health, Trino Gold data, dashboard, and four chart definitions passed."
