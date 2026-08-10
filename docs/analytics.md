# Trino and dbt Analytics

## Topology

`Iceberg Silver on MinIO → Trino → dbt staging → dbt Gold on Iceberg`

Trino 483 runs as a single local coordinator. Its `lakehouse` catalog connects
to `http://iceberg-rest:8181` and reads MinIO with Trino's native S3
filesystem. Docker clients use `trino:8080`; host clients use
`localhost:8082`.

## Models

| Relation | Materialization | Grain | Purpose |
|---|---|---|---|
| `silver_analytics.stg_stock_trades` | View | Event | Stable analytical Silver projection |
| `gold.gold_stock_metrics_1m` | Iceberg table | Symbol and event-time minute | OHLC, trade count, volume, average, and VWAP |
| `gold.gold_symbol_summary` | Iceberg table | Symbol | Lifetime counts, volume, price range, timestamps, and VWAP |

Open and close are selected by source-event timestamp. Event ID is the
deterministic tie-breaker when two trades have the same timestamp.

## Data quality

`dbt build` checks required source and model fields, unique event IDs, the
supported schema version, positive price/size, unique Gold model grains, and
unique symbol summaries. Source freshness uses `lakehouse_written_at`, warns
after ten minutes, and errors after one hour. A warning is expected when the
local producer is intentionally idle.

## Commands

```bash
make trino-up
make trino-query SQL='show schemas from lakehouse'
make dbt-debug
make dbt-source-freshness
make dbt-build
make analytics-integration-test
```

Trino UI: <http://localhost:8082>.
