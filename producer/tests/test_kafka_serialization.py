"""Tests for Kafka JSON serialization."""

import json

from producer.src.kafka_producer import serialize_event


def test_serializes_event_as_utf8_json() -> None:
    event = {
        "event_id": "AAPL-test",
        "event_type": "trade",
        "symbol": "AAPL",
        "price": 184.52,
        "size": 100.0,
    }

    serialized = serialize_event(event)

    assert isinstance(serialized, bytes)
    assert json.loads(serialized.decode("utf-8")) == event


def test_serialization_is_deterministic() -> None:
    first = {"symbol": "AAPL", "price": 184.52}
    second = {"price": 184.52, "symbol": "AAPL"}

    assert serialize_event(first) == serialize_event(second)