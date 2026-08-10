# Real-Time Stock Market Data Platform

A production-style portfolio platform built as verified vertical slices.

Current status: Alpaca WebSocket → Python producer → Kafka is implemented.
Milestone 3 adds Flink validation/DLQ routing, event-id deduplication,
event-time watermarks, one-minute OHLC/volume/average/VWAP metrics, and
exactly-once keyed Kafka outputs. Iceberg and later analytics components remain
planned.

## Current data flow

`Alpaca WebSocket → Python producer → Kafka raw topic → Apache Flink → Kafka validated / invalid / metrics topics`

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
```

Kafka UI: <http://localhost:8080>; Flink UI: <http://localhost:8081>.

Use `make logs`, `make flink-jobs`, and `make flink-logs` to inspect the stack.
`make flink-integration-test` runs the controlled Kafka/Flink vertical-slice
check. Copy `.env.example` to `.env` for local producer credentials; never
commit secrets.

## Status

| Component | Status |
|---|---|
| Kafka and Python live ingestion | Implemented and tested |
| Flink Kafka processing slice | Implemented and integration tested |
| Iceberg/MinIO, Trino/dbt, Spark, Airflow | Planned |
| Prometheus/Grafana and BI | Planned |

See [docs/roadmap.md](docs/roadmap.md), [docs/tech-stack.md](docs/tech-stack.md),
and [flink/README.md](flink/README.md).

## License

See [LICENSE](LICENSE).
