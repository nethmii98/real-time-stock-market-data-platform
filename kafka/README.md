# Kafka

Kafka provides the event transport layer for the stock market data platform.

## Initial topic

### `market.stock.trades.v1`

Contains normalized trade events received from the Alpaca market-data stream.

| Setting | Value |
|---|---|
| Partitions | 3 |
| Local replication factor | 1 |
| Retention | 7 days |
| Message key | Stock symbol |
| Value format | JSON |
| Schema version | 1 |

Using the stock symbol as the message key keeps events for the same symbol
in the same Kafka partition.

## Inspect topics

```bash
docker exec stock-platform-kafka \
  /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server localhost:29092 \
  --list