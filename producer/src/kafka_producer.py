"""Kafka publishing utilities."""

from __future__ import annotations

import json
import logging
from typing import Any

from confluent_kafka import KafkaError, KafkaException, Producer

from producer.src.metrics import TRADE_ERRORS, TRADES_PUBLISHED

logger = logging.getLogger(__name__)


def serialize_event(event: dict[str, Any]) -> bytes:
    """Serialize an event to deterministic UTF-8 JSON."""
    return json.dumps(
        event,
        sort_keys=True,
        separators=(",", ":"),
        ensure_ascii=False,
    ).encode("utf-8")


class TradeEventProducer:
    """Publish normalized trade events to Kafka."""

    def __init__(self, bootstrap_servers: str, topic: str) -> None:
        self.topic = topic
        self._producer = Producer(
            {
                "bootstrap.servers": bootstrap_servers,
                "client.id": "alpaca-stock-ingestion",
                "acks": "all",
                "enable.idempotence": True,
                "compression.type": "snappy",
                "linger.ms": 10,
            }
        )

    def publish(self, event: dict[str, Any]) -> None:
        """Publish one event using its stock symbol as the key."""
        symbol = event["symbol"]

        try:
            self._producer.produce(
                topic=self.topic,
                key=symbol.encode("utf-8"),
                value=serialize_event(event),
                on_delivery=self._delivery_report,
            )

            # Runs delivery callbacks and serves producer events.
            self._producer.poll(0)

        except BufferError:
            logger.warning("Kafka producer queue is full; waiting for delivery")
            self._producer.poll(1)

            self._producer.produce(
                topic=self.topic,
                key=symbol.encode("utf-8"),
                value=serialize_event(event),
                on_delivery=self._delivery_report,
            )

        except KafkaException:
            logger.exception(
                "Failed to queue event for Kafka",
                extra={"event_id": event.get("event_id")},
            )
            raise

    @staticmethod
    def _delivery_report(error: KafkaError | None, message: Any) -> None:
        """Log the result of an asynchronous Kafka delivery."""
        if error is not None:
            TRADE_ERRORS.labels(type="delivery").inc()
            logger.error(
                "Kafka message delivery failed",
                extra={"error": str(error)},
            )
            return

        TRADES_PUBLISHED.inc()

        logger.debug(
            "Kafka message delivered",
            extra={
                "topic": message.topic(),
                "partition": message.partition(),
                "offset": message.offset(),
            },
        )

    def close(self, timeout_seconds: float = 10.0) -> None:
        """Flush queued messages before shutting down."""
        remaining = self._producer.flush(timeout_seconds)

        if remaining:
            logger.warning(
                "%s Kafka messages remained undelivered during shutdown",
                remaining,
            )
