#!/usr/bin/env python3
import argparse

from pyspark.sql import DataFrame, functions as F, types as T

from common import spark_session


TRADE_SCHEMA = T.StructType(
    [
        T.StructField("event_id", T.StringType(), False),
        T.StructField("event_type", T.StringType(), False),
        T.StructField("symbol", T.StringType(), False),
        T.StructField("price", T.DecimalType(18, 6), False),
        T.StructField("size", T.DecimalType(18, 6), False),
        T.StructField("exchange", T.StringType(), True),
        T.StructField("source_timestamp", T.TimestampType(), False),
        T.StructField("ingested_at", T.TimestampType(), False),
        T.StructField("processed_at", T.TimestampType(), True),
        T.StructField("source", T.StringType(), False),
        T.StructField("feed", T.StringType(), True),
        T.StructField("schema_version", T.IntegerType(), False),
    ]
)


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Idempotently backfill Iceberg trades")
    parser.add_argument("--input", required=True, help="JSONL or Parquet input path")
    parser.add_argument("--format", choices=("json", "parquet"), default="json")
    return parser.parse_args()


def validate(df: DataFrame) -> DataFrame:
    required = [
        "event_id", "event_type", "symbol", "price", "size",
        "source_timestamp", "ingested_at", "source", "schema_version",
    ]
    condition = F.lit(True)
    for column in required:
        condition = condition & F.col(column).isNotNull()
    condition = condition & (F.trim("event_id") != "")
    condition = condition & (F.col("event_type") == "trade")
    condition = condition & (F.trim("symbol") != "")
    condition = condition & (F.col("price") > 0) & (F.col("size") > 0)
    condition = condition & (F.col("schema_version") == 1)
    return df.filter(condition)


def main() -> None:
    args = parse_args()
    spark = spark_session("stock-trade-historical-backfill")
    catalog = spark.conf.get("spark.sql.defaultCatalog", "lakehouse")
    reader = spark.read.schema(TRADE_SCHEMA)
    trades = reader.json(args.input) if args.format == "json" else reader.parquet(args.input)
    trades = (
        validate(trades)
        .dropDuplicates(["event_id"])
        .withColumn("processed_at", F.coalesce("processed_at", F.current_timestamp()))
        .withColumn("lakehouse_written_at", F.current_timestamp())
    )
    if trades.limit(1).count() == 0:
        raise ValueError("Backfill contains no valid version-1 trade records")

    trades.createOrReplaceTempView("backfill_trades")
    columns = [field.name for field in trades.schema.fields]
    projection = ", ".join(columns)
    source_projection = ", ".join(f"source.{column}" for column in columns)
    for layer in ("bronze", "silver"):
        spark.sql(
            f"""
            MERGE INTO {catalog}.{layer}.stock_trades target
            USING backfill_trades source
            ON target.event_id = source.event_id
            WHEN NOT MATCHED THEN INSERT ({projection}) VALUES ({source_projection})
            """
        )
    print(f"backfill_valid_rows={trades.count()}")
    spark.stop()


if __name__ == "__main__":
    main()
