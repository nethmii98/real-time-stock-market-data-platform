"""Application entry point for the Alpaca-to-Kafka producer."""

from __future__ import annotations

import logging
import signal
import sys
import time
from typing import Any

from pydantic import ValidationError

from producer.src.alpaca_client import AlpacaTradeStream
from producer.src.config import Settings, get_settings
from producer.src.event_mapper import map_trade
from producer.src.kafka_producer import TradeEventProducer
from producer.src.metrics import (
    CONNECTED,
    TRADE_ERRORS,
    TRADES_RECEIVED,
    start_metrics_server,
)

logger = logging.getLogger(__name__)


def configure_logging(log_level: str) -> None:
    """Configure application logging."""
    logging.basicConfig(
        level=getattr(logging, log_level),
        format=(
            "%(asctime)s %(levelname)s "
            "%(name)s %(message)s"
        ),
    )


def run(settings: Settings) -> None:
    """Run the streaming ingestion application."""
    start_metrics_server(settings.metrics_port)
    kafka_producer = TradeEventProducer(
        bootstrap_servers=settings.kafka_bootstrap_servers,
        topic=settings.kafka_trades_topic,
    )

    async def handle_trade(trade: Any) -> None:
        TRADES_RECEIVED.inc()
        try:
            event = map_trade(
                trade,
                feed=settings.alpaca_data_feed,
            )
            kafka_producer.publish(event)

            logger.info(
                "Published trade",
                extra={
                    "event_id": event["event_id"],
                    "symbol": event["symbol"],
                },
            )
        except (TypeError, ValueError):
            TRADE_ERRORS.labels(type="validation").inc()
            logger.exception("Rejected invalid Alpaca trade")
        except Exception:
            TRADE_ERRORS.labels(type="unexpected").inc()
            logger.exception("Unexpected trade processing error")

    stream = AlpacaTradeStream(
        api_key=settings.alpaca_api_key,
        secret_key=settings.alpaca_secret_key,
        feed=settings.alpaca_data_feed,
        symbols=settings.stock_symbols,
        handler=handle_trade,
    )

    shutdown_requested = False

    def handle_shutdown(signum: int, _frame: Any) -> None:
        nonlocal shutdown_requested

        if shutdown_requested:
            return

        shutdown_requested = True
        logger.info("Received shutdown signal %s", signum)
        stream.stop()

    signal.signal(signal.SIGINT, handle_shutdown)
    signal.signal(signal.SIGTERM, handle_shutdown)

    retry_delay_seconds = 5
    max_retry_delay_seconds = 60

    try:
        while not shutdown_requested:
            try:
                CONNECTED.set(1)
                stream.run()

                if not shutdown_requested:
                    logger.warning(
                        "Alpaca stream stopped unexpectedly; reconnecting in %s seconds",
                        retry_delay_seconds,
                    )

            except Exception:
                CONNECTED.set(0)
                if shutdown_requested:
                    break

                logger.exception(
                    "Alpaca stream connection failed; reconnecting in %s seconds",
                    retry_delay_seconds,
                )

            if not shutdown_requested:
                time.sleep(retry_delay_seconds)
                retry_delay_seconds = min(
                    retry_delay_seconds * 2,
                    max_retry_delay_seconds,
                )

    finally:
        CONNECTED.set(0)
        stream.stop()
        kafka_producer.close()
        logger.info("Producer shutdown complete")


def main() -> int:
    """Load configuration and run the application."""
    try:
        settings = get_settings()
    except ValidationError as error:
        print("Invalid application configuration:", file=sys.stderr)
        print(error, file=sys.stderr)
        return 2

    configure_logging(settings.log_level)

    try:
        run(settings)
    except KeyboardInterrupt:
        logger.info("Interrupted by user")
    except Exception:
        logger.exception("Producer terminated unexpectedly")
        return 1

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
