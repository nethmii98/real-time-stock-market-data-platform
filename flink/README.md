# Apache Flink stream processing

This Java/Flink 2.0.1 project contains the validated Kafka processing job and a
checkpointed writer that persists validated trades to Iceberg on MinIO.

## Topology

`market.stock.trades.v1` → safe parsing/validation → invalid side output →
24-hour event-id deduplication → 10-second out-of-order watermarks → one-minute
event-time OHLC/volume/average/VWAP windows → keyed Kafka sinks.

Outputs are `market.stock.trades.validated.v1`,
`market.stock.trades.invalid.v1`, and `market.stock.metrics.1m.v1`. Valid and
metric keys are the normalized symbol. Invalid keys use a safely parsed symbol
or `unknown`.

The lakehouse topology is
`market.stock.trades.validated.v1 → IcebergLakehouseJob → REST catalog → bronze.stock_trades + silver.stock_trades → MinIO`.

## Develop and run

From the repository root:

```bash
make flink-test
make flink-build
make up
make flink-submit
make iceberg-submit
make flink-jobs
make flink-logs
```

Kafka UI is at <http://localhost:8080>; Flink UI is at
<http://localhost:8081>; MinIO Console is at <http://localhost:9001>. Run
`make flink-integration-test` for Kafka-to-Flink-to-Kafka and
`make iceberg-integration-test` for Kafka-to-Iceberg persistence, snapshots,
and time-travel reads.

## Configuration

Required variables are `FLINK_KAFKA_BOOTSTRAP_SERVERS`, `FLINK_INPUT_TOPIC`,
`FLINK_VALID_OUTPUT_TOPIC`, `FLINK_INVALID_OUTPUT_TOPIC`,
`FLINK_METRICS_OUTPUT_TOPIC`, and `FLINK_CONSUMER_GROUP`. Timing and recovery
settings are configurable with the checkpoint, watermark, idle-partition,
deduplication TTL, checkpoint storage, and restart variables documented in
`.env.example`. Docker clients use `kafka:29092`; host clients use
`localhost:9092`.

The Iceberg job additionally uses `ICEBERG_INPUT_TOPIC`,
`ICEBERG_CONSUMER_GROUP`, `ICEBERG_CATALOG_NAME`, `ICEBERG_CATALOG_URI`,
`ICEBERG_WAREHOUSE`, `ICEBERG_S3_ENDPOINT`, `ICEBERG_S3_REGION`, MinIO
credentials, and `ICEBERG_CHECKPOINT_INTERVAL_MS`. Docker services use
`http://iceberg-rest:8181` and `http://minio:9000`; these are not localhost
addresses because the clients run inside the Compose network.

Exactly-once sinks use unique transactional-id prefixes and commit on
checkpoints. Their ten-minute transaction timeout stays below Kafka's local
broker maximum. Checkpoints run every 10 seconds by default with a 60-second
timeout, five-second minimum pause, one concurrent checkpoint, and persistent
Docker-volume-backed filesystem storage. See
`docs/testing/flink-failure-recovery.md` for the recovery exercise.

Iceberg sinks commit Bronze and Silver snapshots only after completed
checkpoints. Important source and sink operators have stable UIDs/prefixes.
Table definitions, partitioning, evolution, and manual inspection commands are
documented in `docs/lakehouse.md` and `docs/testing/iceberg-integration.md`.
