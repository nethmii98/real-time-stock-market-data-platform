"""Expose Silver data freshness obtained through Trino."""

import os
import threading
import time
from datetime import datetime, timezone

import requests
from prometheus_client import Gauge, start_http_server

FRESHNESS = Gauge("stock_platform_data_freshness_seconds", "Age of the newest Silver trade")
QUERY_OK = Gauge("stock_platform_freshness_query_success", "Whether the latest Trino query succeeded")


def query_latest_timestamp() -> datetime | None:
    endpoint = os.getenv("TRINO_URL", "http://trino:8080") + "/v1/statement"
    response = requests.post(
        endpoint,
        headers={"X-Trino-User": "freshness-exporter"},
        data="SELECT CAST(max(source_timestamp) AS VARCHAR) FROM lakehouse.silver.stock_trades",
        timeout=10,
    )
    response.raise_for_status()
    payload = response.json()
    while payload.get("nextUri"):
        response = requests.get(payload["nextUri"], timeout=10)
        response.raise_for_status()
        payload = response.json()
        if payload.get("data"):
            value = payload["data"][0][0]
            return datetime.fromisoformat(value.replace(" UTC", "+00:00").replace("Z", "+00:00")) if value else None
        if payload.get("error"):
            raise RuntimeError(payload["error"]["message"])
    return None


def collect_forever() -> None:
    interval = int(os.getenv("FRESHNESS_QUERY_INTERVAL_SECONDS", "30"))
    while True:
        try:
            latest = query_latest_timestamp()
            if latest is not None:
                FRESHNESS.set(max(0, (datetime.now(timezone.utc) - latest).total_seconds()))
            QUERY_OK.set(1)
        except Exception:
            QUERY_OK.set(0)
        time.sleep(interval)


if __name__ == "__main__":
    start_http_server(9400)
    threading.Thread(target=collect_forever, daemon=True).start()
    threading.Event().wait()
