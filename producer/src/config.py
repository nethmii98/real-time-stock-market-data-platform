from functools import lru_cache
from typing import Annotated, Literal

from pydantic import Field, field_validator
from pydantic_settings import BaseSettings, NoDecode, SettingsConfigDict


class Settings(BaseSettings):
    """Validated producer settings."""

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        case_sensitive=True,
        extra="ignore",
    )

    alpaca_api_key: str = Field(alias="ALPACA_API_KEY", min_length=1)
    alpaca_secret_key: str = Field(alias="ALPACA_SECRET_KEY", min_length=1)
    alpaca_data_feed: Literal["iex", "sip"] = Field(
        default="iex",
        alias="ALPACA_DATA_FEED",
    )

    kafka_bootstrap_servers: str = Field(
        default="localhost:9092",
        alias="KAFKA_BOOTSTRAP_SERVERS",
        min_length=1,
    )
    kafka_trades_topic: str = Field(
        default="market.stock.trades.v1",
        alias="KAFKA_TRADES_TOPIC",
        min_length=1,
    )

    stock_symbols: Annotated[list[str], NoDecode] = Field(
        alias="STOCK_SYMBOLS",
)

    log_level: Literal["DEBUG", "INFO", "WARNING", "ERROR", "CRITICAL"] = Field(
        default="INFO",
        alias="LOG_LEVEL",
    )
    metrics_port: int = Field(default=8000, alias="PRODUCER_METRICS_PORT", ge=1, le=65535)

    @field_validator("stock_symbols", mode="before")
    @classmethod
    def parse_symbols(cls, value: str | list[str]) -> list[str]:
        """Convert a comma-separated symbol string to a validated list."""
        if isinstance(value, list):
            symbols = value
        else:
            symbols = value.split(",")

        normalized = [symbol.strip().upper() for symbol in symbols if symbol.strip()]

        if not normalized:
            raise ValueError("STOCK_SYMBOLS must contain at least one symbol")

        if len(set(normalized)) != len(normalized):
            raise ValueError("STOCK_SYMBOLS must not contain duplicate symbols")

        return normalized


@lru_cache
def get_settings() -> Settings:
    """Load and cache application settings."""
    return Settings()
