import os

from pyspark.sql import SparkSession


def required_env(name: str) -> str:
    value = os.getenv(name)
    if value is None or not value.strip():
        raise ValueError(f"Missing required environment variable: {name}")
    return value.strip()


def positive_int_env(name: str, default: int) -> int:
    raw = os.getenv(name, str(default))
    value = int(raw)
    if value <= 0:
        raise ValueError(f"{name} must be greater than zero")
    return value


def spark_session(app_name: str) -> SparkSession:
    catalog = os.getenv("SPARK_ICEBERG_CATALOG", "lakehouse")
    builder = (
        SparkSession.builder.appName(app_name)
        .master(os.getenv("SPARK_MASTER", "local[*]"))
        .config(
            "spark.sql.extensions",
            "org.apache.iceberg.spark.extensions.IcebergSparkSessionExtensions",
        )
        .config(
            f"spark.sql.catalog.{catalog}",
            "org.apache.iceberg.spark.SparkCatalog",
        )
        .config(f"spark.sql.catalog.{catalog}.type", "rest")
        .config(
            f"spark.sql.catalog.{catalog}.uri",
            os.getenv("SPARK_ICEBERG_CATALOG_URI", "http://iceberg-rest:8181"),
        )
        .config(
            f"spark.sql.catalog.{catalog}.warehouse",
            os.getenv("SPARK_ICEBERG_WAREHOUSE", "s3://warehouse/iceberg"),
        )
        .config(
            f"spark.sql.catalog.{catalog}.io-impl",
            "org.apache.iceberg.aws.s3.S3FileIO",
        )
        .config(
            f"spark.sql.catalog.{catalog}.s3.endpoint",
            os.getenv("SPARK_S3_ENDPOINT", "http://minio:9000"),
        )
        .config(f"spark.sql.catalog.{catalog}.s3.path-style-access", "true")
        .config(
            f"spark.sql.catalog.{catalog}.s3.access-key-id",
            required_env("MINIO_ROOT_USER"),
        )
        .config(
            f"spark.sql.catalog.{catalog}.s3.secret-access-key",
            required_env("MINIO_ROOT_PASSWORD"),
        )
        .config(
            f"spark.sql.catalog.{catalog}.client.region",
            os.getenv("SPARK_S3_REGION", "us-east-1"),
        )
        .config("spark.sql.defaultCatalog", catalog)
        .config("spark.sql.session.timeZone", "UTC")
    )
    spark = builder.getOrCreate()
    spark.sparkContext.setLogLevel(os.getenv("SPARK_LOG_LEVEL", "WARN"))
    return spark
