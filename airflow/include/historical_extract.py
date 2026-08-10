#!/usr/bin/env python3
import argparse
import json
import os
from datetime import datetime, timezone
from pathlib import Path

from alpaca.data.enums import DataFeed
from alpaca.data.historical import StockHistoricalDataClient
from alpaca.data.requests import StockTradesRequest

from producer.src.event_mapper import map_trade


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Fetch canonical historical Alpaca trades")
    parser.add_argument("--symbols", required=True)
    parser.add_argument("--start", required=True)
    parser.add_argument("--end", required=True)
    parser.add_argument("--output", required=True)
    return parser.parse_args()


def parse_timestamp(value: str) -> datetime:
    parsed = datetime.fromisoformat(value.replace("Z", "+00:00"))
    if parsed.tzinfo is None:
        parsed = parsed.replace(tzinfo=timezone.utc)
    return parsed.astimezone(timezone.utc)


def main() -> None:
    args = parse_args()
    symbols = sorted({symbol.strip().upper() for symbol in args.symbols.split(",") if symbol.strip()})
    if not symbols:
        raise ValueError("At least one symbol is required")
    start = parse_timestamp(args.start)
    end = parse_timestamp(args.end)
    if start >= end:
        raise ValueError("Historical start must be before end")

    feed = os.getenv("ALPACA_FEED", "iex")
    client = StockHistoricalDataClient(
        os.environ["ALPACA_API_KEY"],
        os.environ["ALPACA_SECRET_KEY"],
    )
    response = client.get_stock_trades(
        StockTradesRequest(
            symbol_or_symbols=symbols,
            start=start,
            end=end,
            feed=DataFeed(feed),
        )
    )
    output = Path(args.output)
    output.parent.mkdir(parents=True, exist_ok=True)
    count = 0
    with output.open("w", encoding="utf-8") as handle:
        for symbol in symbols:
            for trade in response.data.get(symbol, []):
                handle.write(json.dumps(map_trade(trade, feed=feed), separators=(",", ":")) + "\n")
                count += 1
    if count == 0:
        raise RuntimeError("Alpaca returned no trades for the requested interval")
    print(f"historical_trade_rows={count} output={output}")


if __name__ == "__main__":
    main()
