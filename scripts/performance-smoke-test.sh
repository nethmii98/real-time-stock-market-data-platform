#!/usr/bin/env bash
set -euo pipefail

count=${PERF_EVENT_COUNT:-1000}
timeout=${PERF_TIMEOUT_SECONDS:-60}
run_id="perf-$(date +%s)"
payload=$(mktemp)
trap 'rm -f "$payload"' EXIT

for ((i=1; i<=count; i++)); do
  printf '{"event_id":"%s-%d","event_type":"trade","symbol":"PERF","price":100.0,"size":1,"source_timestamp":"%s","ingested_at":"%s","source":"performance-smoke","schema_version":1}\n' \
    "$run_id" "$i" "$(date -u +%Y-%m-%dT%H:%M:%SZ)" "$(date -u +%Y-%m-%dT%H:%M:%SZ)"
done >"$payload"

start=$(date +%s)
docker exec -i stock-platform-kafka /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server kafka:29092 --topic market.stock.trades.v1 <"$payload"

deadline=$((start + timeout))
while (( $(date +%s) < deadline )); do
  observed=$(docker exec stock-platform-kafka /opt/kafka/bin/kafka-console-consumer.sh \
    --bootstrap-server kafka:29092 --topic market.stock.trades.validated.v1 \
    --from-beginning --timeout-ms 3000 2>/dev/null | grep -c "$run_id" || true)
  if (( observed >= count )); then
    elapsed=$(( $(date +%s) - start ))
    printf 'events=%d elapsed_seconds=%d minimum_events_per_second=%d\n' \
      "$count" "$elapsed" "$(( count / (elapsed > 0 ? elapsed : 1) ))"
    exit 0
  fi
done

echo "Timed out: observed $observed of $count validated events in ${timeout}s." >&2
exit 1
