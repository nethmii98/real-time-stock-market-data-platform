"""Map Alpaca trade messages to the platform's canonical event format."""

from __future__ import annotations

import hashlib
import json
from datetime import datetime, timezone
from decimal import Decimal
from typing import Any


REQUIRED_EVENT_FIELDS = {
    "event_id",
    "event_type",
    "symbol",
    "price",
    "size",
    "exchange",
    "source_timestamp",
    "ingested_at",
    "source",
    "feed",
    "schema_version",
}


def _isoformat_utc(value: datetime | str) -> str:
    """Return an ISO-8601 UTC timestamp ending in Z."""
    if isinstance(value, str):
        parsed = datetime.fromisoformat(value.replace("Z", "+00:00"))
    else:
        parsed = value

    if parsed.tzinfo is None:
        parsed = parsed.replace(tzinfo=timezone.utc)

    return parsed.astimezone(timezone.utc).isoformat().replace("+00:00", "Z")


def generate_event_id(
    *,
    symbol: str,
    source_timestamp: str,
    price: float,
    size: float,
    exchange: str,
    source_trade_id: str | None = None,
) -> str:
    """
    Generate a deterministic event identifier.

    The same source trade produces the same ID during replay.
    """
    identity = {
        "symbol": symbol,
        "source_timestamp": source_timestamp,
        "price": str(Decimal(str(price))),
        "size": str(Decimal(str(size))),
        "exchange": exchange,
        "source_trade_id": source_trade_id or "",
    }

    canonical = json.dumps(
        identity,
        sort_keys=True,
        separators=(",", ":"),
    ).encode("utf-8")

    digest = hashlib.sha256(canonical).hexdigest()[:24]
    return f"{symbol}-{digest}"


def map_trade(
    trade: Any,
    *,
    feed: str,
    ingested_at: datetime | None = None,
) -> dict[str, Any]:
    """Normalize an Alpaca trade object or dictionary."""

    def read(field: str, default: Any = None) -> Any:
        if isinstance(trade, dict):
            return trade.get(field, default)
        return getattr(trade, field, default)

    symbol = str(read("symbol") or read("S") or "").upper()
    price = read("price", read("p"))
    size = read("size", read("s"))
    exchange = str(read("exchange", read("x", "UNKNOWN")))
    timestamp = read("timestamp", read("t"))
    source_trade_id = read("id", read("i"))

    if not symbol:
        raise ValueError("Trade is missing symbol")
    if price is None:
        raise ValueError("Trade is missing price")
    if size is None:
        raise ValueError("Trade is missing size")
    if timestamp is None:
        raise ValueError("Trade is missing timestamp")

    source_timestamp = _isoformat_utc(timestamp)
    ingestion_timestamp = _isoformat_utc(
        ingested_at or datetime.now(timezone.utc)
    )

    event = {
        "event_id": generate_event_id(
            symbol=symbol,
            source_timestamp=source_timestamp,
            price=float(price),
            size=float(size),
            exchange=exchange,
            source_trade_id=str(source_trade_id) if source_trade_id else None,
        ),
        "event_type": "trade",
        "symbol": symbol,
        "price": float(price),
        "size": float(size),
        "exchange": exchange,
        "source_timestamp": source_timestamp,
        "ingested_at": ingestion_timestamp,
        "source": "alpaca",
        "feed": feed,
        "schema_version": 1,
    }

    validate_event(event)
    return event


def validate_event(event: dict[str, Any]) -> None:
    """Validate that the normalized event contains required fields."""
    missing = REQUIRED_EVENT_FIELDS - event.keys()

    if missing:
        raise ValueError(
            f"Normalized event is missing fields: {sorted(missing)}"
        )

    if not event["symbol"]:
        raise ValueError("symbol cannot be empty")

    if event["price"] <= 0:
        raise ValueError("price must be greater than zero")

    if event["size"] <= 0:
        raise ValueError("size must be greater than zero")