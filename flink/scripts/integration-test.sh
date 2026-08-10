#!/usr/bin/env bash
set -euo pipefail

compose=(docker compose -f infrastructure/docker/docker-compose.yml)
jar=/opt/flink/usrlib/stock-stream-processing-1.0.0.jar

"${compose[@]}" up -d kafka topic-init flink-jobmanager flink-taskmanager
docker exec stock-platform-flink-jobmanager flink list | grep -q 'Stock Streaming Job' || \
  docker exec stock-platform-flink-jobmanager flink run -d \
    -c com.portfolio.stockplatform.StockStreamingJob "$jar"

publish() {
  printf '%s\n' "$1" | docker exec -i stock-platform-kafka \
    /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server kafka:29092 \
    --topic market.stock.trades.v1
}

base='{"event_id":"integration-1","event_type":"trade","symbol":"AAPL","price":100,"size":2,"source_timestamp":"2026-08-07T12:00:10Z","ingested_at":"2026-08-07T12:00:11Z","source":"integration","schema_version":1}'
publish "$base"
publish "$base"
publish '{"event_id":"integration-invalid","event_type":"trade","symbol":"MSFT","price":-1,"size":1,"source_timestamp":"2026-08-07T12:00:20Z","ingested_at":"2026-08-07T12:00:21Z","source":"integration","schema_version":1}'
publish 'not-json'
publish '{"event_id":"integration-watermark","event_type":"trade","symbol":"AAPL","price":101,"size":1,"source_timestamp":"2026-08-07T12:01:20Z","ingested_at":"2026-08-07T12:01:21Z","source":"integration","schema_version":1}'

sleep 15
consume() {
  docker exec stock-platform-kafka /opt/kafka/bin/kafka-console-consumer.sh \
    --bootstrap-server kafka:29092 --topic "$1" --from-beginning \
    --timeout-ms 10000 --property print.key=true --property key.separator='|' 2>/dev/null || true
}
validated=$(consume market.stock.trades.validated.v1)
invalid=$(consume market.stock.trades.invalid.v1)
metrics=$(consume market.stock.metrics.1m.v1)

[[ $(grep -c 'integration-1' <<<"$validated") -eq 1 ]]
grep -q 'MSFT|.*VALIDATION_ERROR' <<<"$invalid"
grep -q 'unknown|.*DESERIALIZATION_ERROR' <<<"$invalid"
grep -q 'AAPL|.*"trade_count":1.*"total_volume":2' <<<"$metrics"
echo 'Flink Kafka integration test passed.'
