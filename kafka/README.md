# Kafka

Kafka 4.3.1 is the local durable transport. Host clients connect to
`localhost:9092`; containers connect to `kafka:29092`.

| Topic | Purpose | Key | Retention |
|---|---|---|---|
| `market.stock.trades.v1` | Normalized producer events | symbol | 7 days |
| `market.stock.trades.validated.v1` | Valid, deduplicated trades | symbol | 7 days |
| `market.stock.trades.invalid.v1` | DLQ records | symbol or `unknown` | 14 days |
| `market.stock.metrics.1m.v1` | One-minute metrics | symbol | 30 days |

All topics have three partitions and replication factor one locally. Compose
creates them idempotently. Run `make topics`, or inspect records at
<http://localhost:8080>. The complete declarative inventory is in `topics.yml`.
