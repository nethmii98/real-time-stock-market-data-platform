# Apache Flink stream processing

This Java/Flink 2.2.1 job consumes normalized Alpaca trades and provides the
validated Kafka vertical slice used before the lakehouse milestone.

## Topology

`market.stock.trades.v1` → safe parsing/validation → invalid side output →
24-hour event-id deduplication → 10-second out-of-order watermarks → one-minute
event-time OHLC/volume/average/VWAP windows → keyed Kafka sinks.

Outputs are `market.stock.trades.validated.v1`,
`market.stock.trades.invalid.v1`, and `market.stock.metrics.1m.v1`. Valid and
metric keys are the normalized symbol. Invalid keys use a safely parsed symbol
or `unknown`.

## Develop and run

From the repository root:

```bash
make flink-test
make flink-build
make up
make flink-submit
make flink-jobs
make flink-logs
```

Kafka UI is at <http://localhost:8080>; Flink UI is at
<http://localhost:8081>. Run `make flink-integration-test` for the reproducible
Kafka-to-Flink-to-Kafka check.

## Configuration

Required variables are `FLINK_KAFKA_BOOTSTRAP_SERVERS`, `FLINK_INPUT_TOPIC`,
`FLINK_VALID_OUTPUT_TOPIC`, `FLINK_INVALID_OUTPUT_TOPIC`,
`FLINK_METRICS_OUTPUT_TOPIC`, and `FLINK_CONSUMER_GROUP`. Timing and recovery
settings are configurable with the checkpoint, watermark, idle-partition,
deduplication TTL, checkpoint storage, and restart variables documented in
`.env.example`. Docker clients use `kafka:29092`; host clients use
`localhost:9092`.

Exactly-once sinks use unique transactional-id prefixes and commit on
checkpoints. Their ten-minute transaction timeout stays below Kafka's local
broker maximum. Checkpoints run every 10 seconds by default with a 60-second
timeout, five-second minimum pause, one concurrent checkpoint, and persistent
Docker-volume-backed filesystem storage. See
`docs/testing/flink-failure-recovery.md` for the recovery exercise.
