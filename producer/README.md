# Alpaca Stock Trade Producer

The producer receives real-time stock trades from the Alpaca WebSocket API,
normalizes them into the platform event schema, and publishes them to Kafka.

## Current data flow

```text
Alpaca WebSocket
        |
        v
Python ingestion service
        |
        v
market.stock.trades.v1