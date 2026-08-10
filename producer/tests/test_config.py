"""Tests for environment configuration."""

import pytest
from pydantic import ValidationError

from producer.src.config import Settings


def valid_environment() -> dict[str, str]:
    return {
        "ALPACA_API_KEY": "test-key",
        "ALPACA_SECRET_KEY": "test-secret",
        "ALPACA_DATA_FEED": "iex",
        "KAFKA_BOOTSTRAP_SERVERS": "localhost:9092",
        "KAFKA_TRADES_TOPIC": "market.stock.trades.v1",
        "STOCK_SYMBOLS": "AAPL,MSFT,NVDA",
        "LOG_LEVEL": "INFO",
    }


def test_loads_and_normalizes_symbols(
    monkeypatch: pytest.MonkeyPatch,
) -> None:
    for name, value in valid_environment().items():
        monkeypatch.setenv(name, value)

    settings = Settings(_env_file=None)

    assert settings.stock_symbols == ["AAPL", "MSFT", "NVDA"]
    assert settings.alpaca_data_feed == "iex"
    assert settings.metrics_port == 8000


def test_missing_api_key_fails(
    monkeypatch: pytest.MonkeyPatch,
) -> None:
    environment = valid_environment()
    environment.pop("ALPACA_API_KEY")

    for name, value in environment.items():
        monkeypatch.setenv(name, value)

    monkeypatch.delenv("ALPACA_API_KEY", raising=False)

    with pytest.raises(ValidationError):
        Settings(_env_file=None)


def test_duplicate_symbols_fail(
    monkeypatch: pytest.MonkeyPatch,
) -> None:
    environment = valid_environment()
    environment["STOCK_SYMBOLS"] = "AAPL,MSFT,AAPL"

    for name, value in environment.items():
        monkeypatch.setenv(name, value)

    with pytest.raises(ValidationError):
        Settings(_env_file=None)
