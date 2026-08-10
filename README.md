# Real-Time Stock Market Data Platform

A production-style portfolio platform built as verified vertical slices.

Current status: the live ingestion and Flink processing slices are implemented,
and validated trades are persisted to Bronze and Silver Apache Iceberg tables
in MinIO through an Iceberg REST catalog. Trino/dbt and later components remain
planned.

## Current data flow

`Alpaca WebSocket → Python producer → Kafka → Apache Flink → Kafka validated topic → Flink → Iceberg Bronze/Silver on MinIO`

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
```

Kafka UI: <http://localhost:8080>; Flink UI: <http://localhost:8081>.
MinIO API and console are at <http://localhost:9000> and
<http://localhost:9001>; the Iceberg REST catalog is at
<http://localhost:8181>.

Use `make logs`, `make flink-jobs`, and `make flink-logs` to inspect the stack.
`make flink-integration-test` checks Kafka/Flink processing, while
`make iceberg-integration-test` verifies persisted rows, snapshots, and
time-travel reads. Copy `.env.example` to `.env` for local producer
credentials; never commit secrets.

## Status

| Component | Status |
|---|---|
| Kafka and Python live ingestion | Implemented and tested |
| Flink Kafka processing slice | Implemented and integration tested |
| Iceberg REST catalog and MinIO Bronze/Silver | Implemented and integration tested |
| Trino/dbt, Spark, Airflow | Planned |
| Prometheus/Grafana and BI | Planned |

See [docs/roadmap.md](docs/roadmap.md), [docs/tech-stack.md](docs/tech-stack.md),
and [flink/README.md](flink/README.md).

## License

See [LICENSE](LICENSE).
