# dbt analytics

The `stock_market_analytics` project reads `lakehouse.silver.stock_trades`
through Trino, exposes a stable staging view, and materializes Gold Iceberg
tables for one-minute OHLCV/VWAP metrics and per-symbol summaries.

From the repository root:

```bash
make dbt-debug
make dbt-source-freshness
make dbt-build
make trino-query SQL='select * from lakehouse.gold.gold_symbol_summary'
```

The Docker profile uses `trino:8080`. A host-installed dbt client should use
`localhost:8082` instead. Source, model, generic, and singular data-quality
tests are run by `dbt build`; freshness is a separate command so delayed local
market activity can be diagnosed independently.
