# Apache Superset

Superset connects to Trino and visualizes the dbt Gold stock-market models.

```bash
make superset-up
make superset-bootstrap
make superset-test
make superset-logs
```

UI: <http://localhost:8088> (`admin` / `admin` with example settings).
The `Stock Market Analytics` dashboard is created by the version-controlled
bootstrap script and uses `gold_stock_metrics_1m` and `gold_symbol_summary`.

