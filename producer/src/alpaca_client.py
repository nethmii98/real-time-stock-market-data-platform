"""Alpaca real-time stock trade client."""

from __future__ import annotations

import logging
from collections.abc import Awaitable, Callable
from typing import Any

from alpaca.data.enums import DataFeed
from alpaca.data.live import StockDataStream

logger = logging.getLogger(__name__)

TradeHandler = Callable[[Any], Awaitable[None]]


class AlpacaTradeStream:
    """Manage the Alpaca market-data WebSocket connection."""

    def __init__(
        self,
        *,
        api_key: str,
        secret_key: str,
        feed: str,
        symbols: list[str],
        handler: TradeHandler,
    ) -> None:
        self.symbols = symbols

        self._stream = StockDataStream(
            api_key=api_key,
            secret_key=secret_key,
            feed=DataFeed(feed),
        )

        self._stream.subscribe_trades(handler, *symbols)

    def run(self) -> None:
        """Start the blocking Alpaca stream."""
        logger.info(
            "Starting Alpaca trade stream for symbols: %s",
            ",".join(self.symbols),
        )
        self._stream.run()

    def stop(self) -> None:
        """Request a clean stream shutdown."""
        logger.info("Stopping Alpaca trade stream")
        self._stream.stop()