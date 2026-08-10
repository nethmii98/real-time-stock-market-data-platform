#!/usr/bin/env python3
import argparse
from datetime import datetime, timedelta, timezone

from common import positive_int_env, spark_session


ALLOWED_TABLES = {
    "bronze.stock_trades",
    "silver.stock_trades",
    "gold.gold_stock_metrics_1m",
    "gold.gold_symbol_summary",
}


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Run bounded Iceberg table maintenance")
    parser.add_argument("--table", default="silver.stock_trades", choices=sorted(ALLOWED_TABLES))
    parser.add_argument("--skip-expire", action="store_true")
    return parser.parse_args()


def main() -> None:
    args = parse_args()
    spark = spark_session("stock-platform-iceberg-maintenance")
    catalog = spark.conf.get("spark.sql.defaultCatalog", "lakehouse")
    target_size = positive_int_env("SPARK_COMPACTION_TARGET_BYTES", 134_217_728)
    retention_hours = positive_int_env("SPARK_SNAPSHOT_RETENTION_HOURS", 168)
    retain_last = positive_int_env("SPARK_SNAPSHOT_RETAIN_LAST", 3)
    qualified_table = f"{catalog}.{args.table}"

    spark.sql(
        f"CALL {catalog}.system.rewrite_data_files("
        f"table => '{qualified_table}', strategy => 'binpack', "
        f"options => map('target-file-size-bytes', '{target_size}'))"
    ).show(truncate=False)
    spark.sql(f"CALL {catalog}.system.rewrite_manifests(table => '{qualified_table}')").show(truncate=False)
    if not args.skip_expire:
        cutoff = datetime.now(timezone.utc) - timedelta(hours=retention_hours)
        cutoff_sql = cutoff.strftime("%Y-%m-%d %H:%M:%S.%f")[:-3]
        spark.sql(
            f"CALL {catalog}.system.expire_snapshots("
            f"table => '{qualified_table}', older_than => TIMESTAMP '{cutoff_sql}', "
            f"retain_last => {retain_last})"
        ).show(truncate=False)
    spark.stop()


if __name__ == "__main__":
    main()
