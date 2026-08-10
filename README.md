# Real-Time Stock Market Data Platform

A production-style portfolio platform built as verified vertical slices.

Current status: live ingestion, Flink processing, Iceberg Bronze/Silver
persistence, and Trino/dbt Gold analytics are implemented. Spark provides
idempotent historical backfills, reconciliation, compaction, and Iceberg
maintenance. Airflow orchestrates historical ingestion, Spark maintenance,
reconciliation, and dbt refreshes. Prometheus and Grafana provide operational
monitoring. Superset provides the implemented BI dashboard over Trino Gold.
Production-readiness tooling now adds local CI parity, end-to-end and
performance smoke runners, generated local secrets, health checks, and safe
cleanup. The deployment remains a single-host portfolio environment, not a
high-availability production cluster.

## Current data flow

`Alpaca WebSocket → Python producer → Kafka → Flink → Iceberg Bronze/Silver on MinIO → Trino → dbt Gold`

`Alpaca Historical REST → Airflow → Spark backfill/reconciliation → Iceberg → dbt Gold`

The broader target architecture is shown below; component status and design
details are in [docs/architecture.md](docs/architecture.md).

![System architecture](architecture/diagrams/system-overview.png)

## Local development

```bash
make install
make test
make flink-test
make flink-build
make up
make flink-submit
make iceberg-submit
make trino-up
make dbt-build
make spark-test
make spark-reconcile
make airflow-up
make airflow-test
make observability-up
make observability-test
make superset-up
make superset-test
make ci-local
make health
```

Kafka UI: <http://localhost:8080>; Flink UI: <http://localhost:8081>.
Airflow UI: <http://localhost:8083>.
Prometheus and Grafana: <http://localhost:9090> and <http://localhost:3000>.
Superset: <http://localhost:8088>.
MinIO API and console are at <http://localhost:9000> and
<http://localhost:9001>; the Iceberg REST catalog is at
<http://localhost:8181>.

Use `make logs`, `make flink-jobs`, and `make flink-logs` to inspect the stack.
`make flink-integration-test` checks Kafka/Flink processing, while
`make iceberg-integration-test` verifies persisted rows, snapshots, and
time-travel reads. `make analytics-integration-test` exercises the complete
Iceberg → Trino → dbt Gold slice. Run `make env-init` to generate an ignored
local `.env`, then add Alpaca credentials; never commit secrets. See
[docs/production-readiness.md](docs/production-readiness.md) for full-stack,
end-to-end, performance-smoke, and cleanup procedures.

## Status

| Component | Status |
|---|---|
| Kafka and Python live ingestion | Implemented and tested |
| Flink Kafka processing slice | Implemented and integration tested |
| Iceberg REST catalog and MinIO Bronze/Silver | Implemented and integration tested |
| Trino and dbt Gold analytics | Implemented and integration tested |
| Spark backfills and Iceberg maintenance | Implemented and integration tested |
| Airflow orchestration | Implemented and integration tested |
| Prometheus/Grafana observability | Implemented and integration tested |
| Superset stock analytics dashboard | Implemented and integration tested |
| Local production-readiness controls and CI | Implemented and locally verified |

See [docs/roadmap.md](docs/roadmap.md), [docs/tech-stack.md](docs/tech-stack.md),
and [docs/production-readiness.md](docs/production-readiness.md).

![Stock Market Analytics dashboard](architecture/images/superset-stock-market-dashboard.jpg)

## License

See [LICENSE](LICENSE).
