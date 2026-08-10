#!/usr/bin/env bash
set -euo pipefail

compose=(docker compose -f infrastructure/docker/docker-compose.yml)
jar=/opt/flink/usrlib/stock-stream-processing-1.0.0.jar

"${compose[@]}" up -d kafka topic-init minio minio-init iceberg-rest \
  flink-checkpoint-init flink-jobmanager flink-taskmanager

jobs=$(docker exec stock-platform-flink-jobmanager flink list 2>/dev/null || true)
if ! grep -q 'Stock Streaming Job' <<<"$jobs"; then
  docker exec stock-platform-flink-jobmanager \
    flink run -d -c com.portfolio.stockplatform.StockStreamingJob "$jar"
fi
if ! grep -q 'Iceberg Lakehouse Writer' <<<"$jobs"; then
  docker exec stock-platform-flink-jobmanager \
    flink run -d -c com.portfolio.stockplatform.IcebergLakehouseJob "$jar"
fi

publish() {
  printf '%s\n' "$1" | docker exec -i stock-platform-kafka \
    /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server kafka:29092 \
    --topic market.stock.trades.v1
}

prefix="iceberg-$(date +%s)"
publish "{\"event_id\":\"${prefix}-1\",\"event_type\":\"trade\",\"symbol\":\"AAPL\",\"price\":150.25,\"size\":2,\"source_timestamp\":\"2026-08-10T07:00:10Z\",\"ingested_at\":\"2026-08-10T07:00:11Z\",\"source\":\"integration\",\"schema_version\":1}"
sleep 15
publish "{\"event_id\":\"${prefix}-2\",\"event_type\":\"trade\",\"symbol\":\"MSFT\",\"price\":420.50,\"size\":3,\"source_timestamp\":\"2026-08-10T07:01:10Z\",\"ingested_at\":\"2026-08-10T07:01:11Z\",\"source\":\"integration\",\"schema_version\":1}"
sleep 15

inspect=$(docker exec stock-platform-flink-jobmanager flink run \
  -c com.portfolio.stockplatform.IcebergAdmin "$jar" inspect)
grep -q 'table=lakehouse.bronze.stock_trades' <<<"$inspect"
grep -q 'table=lakehouse.silver.stock_trades' <<<"$inspect"
grep -Eq 'rows=[1-9][0-9]*' <<<"$inspect"
echo "$inspect"
echo 'Kafka to Flink to Iceberg on MinIO integration test passed.'
