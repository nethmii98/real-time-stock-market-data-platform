"""Provision the Trino connection and stock analytics dashboard through Superset's API."""

import os
import time
import json

import requests

BASE = os.getenv("SUPERSET_URL", "http://superset:8088")
USERNAME = os.getenv("SUPERSET_ADMIN_USERNAME", "admin")
PASSWORD = os.getenv("SUPERSET_ADMIN_PASSWORD", "admin")
SESSION = requests.Session()


def require_success(response: requests.Response) -> None:
    if not response.ok:
        raise RuntimeError(f"Superset API {response.status_code}: {response.text}")


def wait_for_api() -> None:
    for _ in range(60):
        try:
            if requests.get(f"{BASE}/health", timeout=5).ok:
                return
        except requests.RequestException:
            pass
        time.sleep(2)
    raise RuntimeError("Superset did not become healthy")


def session_headers() -> dict[str, str]:
    response = SESSION.post(
        f"{BASE}/api/v1/security/login",
        json={"username": USERNAME, "password": PASSWORD, "provider": "db", "refresh": True},
        timeout=10,
    )
    require_success(response)
    token = response.json()["access_token"]
    csrf = SESSION.get(
        f"{BASE}/api/v1/security/csrf_token/",
        headers={"Authorization": f"Bearer {token}"},
        timeout=10,
    )
    require_success(csrf)
    return {"Authorization": f"Bearer {token}", "X-CSRFToken": csrf.json()["result"]}


def list_objects(resource: str, headers: dict[str, str]) -> list[dict]:
    response = SESSION.get(f"{BASE}/api/v1/{resource}/?q=(page_size:100)", headers=headers, timeout=15)
    require_success(response)
    return response.json()["result"]


def ensure_database(headers: dict[str, str]) -> int:
    name = "Stock Platform Trino"
    for item in list_objects("database", headers):
        if item["database_name"] == name:
            return item["id"]
    response = SESSION.post(
        f"{BASE}/api/v1/database/",
        headers=headers,
        json={
            "database_name": name,
            "sqlalchemy_uri": "trino://superset@trino:8080/lakehouse",
            "expose_in_sqllab": True,
            "allow_ctas": False,
            "allow_cvas": False,
            "allow_dml": False,
        },
        timeout=15,
    )
    require_success(response)
    return response.json()["id"]


def ensure_dataset(headers: dict[str, str], database_id: int, table: str) -> int:
    for item in list_objects("dataset", headers):
        if item.get("table_name") == table and item.get("schema") == "gold":
            return item["id"]
    response = SESSION.post(
        f"{BASE}/api/v1/dataset/",
        headers=headers,
        json={"database": database_id, "schema": "gold", "table_name": table},
        timeout=20,
    )
    require_success(response)
    return response.json()["id"]


def simple_metric(column: str, aggregate: str = "SUM") -> dict:
    return {
        "expressionType": "SIMPLE",
        "column": {"column_name": column},
        "aggregate": aggregate,
        "sqlExpression": None,
        "label": f"{aggregate}({column})",
        "optionName": f"metric_{aggregate.lower()}_{column}",
    }


def ensure_dashboard(headers: dict[str, str]) -> int:
    title = "Stock Market Analytics"
    for item in list_objects("dashboard", headers):
        if item.get("dashboard_title") == title:
            return item["id"]
    response = SESSION.post(
        f"{BASE}/api/v1/dashboard/",
        headers=headers,
        json={
            "dashboard_title": title,
            "slug": "stock-market-analytics",
            "published": True,
            "css": "",
            "json_metadata": json.dumps({"timed_refresh_immune_slices": []}),
        },
        timeout=15,
    )
    require_success(response)
    return response.json()["id"]


def ensure_chart(
    headers: dict[str, str], name: str, viz_type: str, dataset_id: int, dashboard_id: int, params: dict
) -> int:
    for item in list_objects("chart", headers):
        if item.get("slice_name") == name:
            return item["id"]
    params.update({"datasource": f"{dataset_id}__table", "viz_type": viz_type})
    response = SESSION.post(
        f"{BASE}/api/v1/chart/",
        headers=headers,
        json={
            "slice_name": name,
            "viz_type": viz_type,
            "datasource_id": dataset_id,
            "datasource_type": "table",
            "dashboards": [dashboard_id],
            "params": json.dumps(params),
        },
        timeout=15,
    )
    require_success(response)
    return response.json()["id"]


def update_dashboard_layout(headers: dict[str, str], dashboard_id: int, chart_ids: list[int]) -> None:
    root, grid = "ROOT_ID", "GRID_ID"
    positions: dict[str, dict | str] = {
        "DASHBOARD_VERSION_KEY": "v2",
        root: {"id": root, "type": "ROOT", "children": [grid]},
        grid: {"id": grid, "type": "GRID", "parents": [root], "children": []},
    }
    for row_number, row_chart_ids in enumerate((chart_ids[:2], chart_ids[2:]), start=1):
        row_id = f"ROW-{row_number}"
        positions[grid]["children"].append(row_id)
        positions[row_id] = {
            "id": row_id,
            "type": "ROW",
            "parents": [root, grid],
            "children": [f"CHART-{chart_id}" for chart_id in row_chart_ids],
            "meta": {"background": "BACKGROUND_TRANSPARENT"},
        }
        for chart_id in row_chart_ids:
            positions[f"CHART-{chart_id}"] = {
                "id": f"CHART-{chart_id}",
                "type": "CHART",
                "parents": [root, grid, row_id],
                "children": [],
                "meta": {"chartId": chart_id, "height": 50, "width": 6},
            }
    response = SESSION.put(
        f"{BASE}/api/v1/dashboard/{dashboard_id}",
        headers=headers,
        json={"position_json": json.dumps(positions), "published": True},
        timeout=15,
    )
    require_success(response)


def main() -> None:
    wait_for_api()
    headers = session_headers()
    if resource := os.getenv("SUPERSET_DEBUG_RESOURCE"):
        response = SESSION.get(f"{BASE}/api/v1/{resource}/_info", headers=headers, timeout=15)
        require_success(response)
        print(json.dumps(response.json(), indent=2))
        return
    database_id = ensure_database(headers)
    metrics_id = ensure_dataset(headers, database_id, "gold_stock_metrics_1m")
    summary_id = ensure_dataset(headers, database_id, "gold_symbol_summary")
    dashboard_id = ensure_dashboard(headers)
    charts = [
        ensure_chart(headers, "Total Trades", "big_number_total", summary_id, dashboard_id, {
            "metric": simple_metric("trade_count"), "time_range": "No filter", "y_axis_format": "SMART_NUMBER"
        }),
        ensure_chart(headers, "Volume by Symbol", "echarts_timeseries_bar", summary_id, dashboard_id, {
            "x_axis": "symbol", "metrics": [simple_metric("total_volume")], "groupby": [],
            "adhoc_filters": [], "order_desc": True, "row_limit": 100, "time_range": "No filter"
        }),
        ensure_chart(headers, "Price and VWAP by Minute", "echarts_timeseries_line", metrics_id, dashboard_id, {
            "x_axis": "window_start", "metrics": [simple_metric("close_price", "AVG"), simple_metric("vwap", "AVG")],
            "groupby": ["symbol"], "adhoc_filters": [], "row_limit": 10000, "time_range": "No filter"
        }),
        ensure_chart(headers, "Symbol Summary", "table", summary_id, dashboard_id, {
            "all_columns": ["symbol", "trade_count", "total_volume", "minimum_price", "maximum_price", "vwap", "last_trade_at"],
            "order_by_cols": ["[\"total_volume\", false]"], "row_limit": 100, "time_range": "No filter"
        }),
    ]
    update_dashboard_layout(headers, dashboard_id, charts)
    print(
        f"database_id={database_id} metrics_dataset_id={metrics_id} "
        f"summary_dataset_id={summary_id} dashboard_id={dashboard_id} chart_ids={charts}"
    )


if __name__ == "__main__":
    main()
