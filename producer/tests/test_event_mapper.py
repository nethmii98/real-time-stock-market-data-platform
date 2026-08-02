"""Tests for Alpaca trade event normalization."""

from datetime import datetime, timezone

import pytest

from producer.src.event_mapper import generate_event_id, map_trade


SAMPLE_TRADE = {
    "symbol": "AAPL",
    "price": 184.52,
    "size": 100,
    "exchange": "V",
    "timestamp": "2026-07-31T12:30:01.123456Z",
    "id": 123456789,
}


def test_maps_alpaca_trade() -> None:
    event = map_trade(
        SAMPLE_TRADE,
        feed="iex",
        ingested_at=datetime(
            2026,
            7,
            31,
            12,
            30,
            1,
            204881,
            tzinfo=timezone.utc,
        ),
    )

    assert event["event_type"] == "trade"
    assert event["symbol"] == "AAPL"
    assert event["price"] == 184.52
    assert event["size"] == 100.0
    assert event["exchange"] == "V"
    assert event["source"] == "alpaca"
    assert event["feed"] == "iex"
    assert event["schema_version"] == 1


def test_event_id_is_stable() -> None:
    first = map_trade(
        SAMPLE_TRADE,
        feed="iex",
        ingested_at=datetime(2026, 7, 31, tzinfo=timezone.utc),
    )

    second = map_trade(
        SAMPLE_TRADE,
        feed="iex",
        ingested_at=datetime(2026, 8, 1, tzinfo=timezone.utc),
    )

    assert first["event_id"] == second["event_id"]
    assert first["ingested_at"] != second["ingested_at"]


def test_generate_event_id_changes_when_source_trade_changes() -> None:
    first = generate_event_id(
        symbol="AAPL",
        source_timestamp="2026-07-31T12:30:01.123456Z",
        price=184.52,
        size=100,
        exchange="V",
        source_trade_id="1",
    )

    second = generate_event_id(
        symbol="AAPL",
        source_timestamp="2026-07-31T12:30:01.123456Z",
        price=184.52,
        size=100,
        exchange="V",
        source_trade_id="2",
    )

    assert first != second


def test_missing_price_fails() -> None:
    trade = dict(SAMPLE_TRADE)
    trade.pop("price")

    with pytest.raises(ValueError, match="missing price"):
        map_trade(trade, feed="iex")