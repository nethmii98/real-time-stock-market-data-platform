"""Prometheus instrumentation for the ingestion service."""

from prometheus_client import Counter, Gauge, start_http_server

TRADES_RECEIVED = Counter("stock_producer_trades_received_total", "Alpaca trades received")
TRADES_PUBLISHED = Counter("stock_producer_trades_published_total", "Trades delivered to Kafka")
TRADE_ERRORS = Counter("stock_producer_trade_errors_total", "Trade processing errors", ["type"])
CONNECTED = Gauge("stock_producer_connected", "Whether the producer stream is running")


def start_metrics_server(port: int) -> None:
    start_http_server(port)
