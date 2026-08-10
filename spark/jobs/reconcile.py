#!/usr/bin/env python3
from common import spark_session


def main() -> None:
    spark = spark_session("stock-trade-reconciliation")
    catalog = spark.conf.get("spark.sql.defaultCatalog", "lakehouse")
    bronze = spark.table(f"{catalog}.bronze.stock_trades")
    silver = spark.table(f"{catalog}.silver.stock_trades")
    bronze_ids = bronze.select("event_id")
    silver_ids = silver.select("event_id")
    metrics = {
        "bronze_rows": bronze.count(),
        "silver_rows": silver.count(),
        "bronze_duplicate_ids": bronze_ids.groupBy("event_id").count().filter("count > 1").count(),
        "silver_duplicate_ids": silver_ids.groupBy("event_id").count().filter("count > 1").count(),
        "missing_from_silver": bronze_ids.join(silver_ids, "event_id", "left_anti").count(),
        "missing_from_bronze": silver_ids.join(bronze_ids, "event_id", "left_anti").count(),
    }
    print(" ".join(f"{key}={value}" for key, value in metrics.items()))
    failures = {key: value for key, value in metrics.items() if key not in {"bronze_rows", "silver_rows"} and value}
    spark.stop()
    if failures:
        raise RuntimeError(f"Lakehouse reconciliation failed: {failures}")


if __name__ == "__main__":
    main()
