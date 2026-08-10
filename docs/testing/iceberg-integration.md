# Iceberg and MinIO Integration Test

Run `make iceberg-integration-test` from the repository root. The script builds
the Flink JAR, starts Kafka, MinIO and Flink, submits the validation and
lakehouse jobs, publishes two controlled trades across separate checkpoint
cycles, and reads each Iceberg snapshot through the Iceberg Java API.

The test asserts that both `bronze.stock_trades` and `silver.stock_trades`
exist and contain records. Snapshot-specific row counts demonstrate time travel
without introducing Trino or Spark before their milestones.

To inspect manually:

```bash
docker exec stock-platform-flink-jobmanager \
  flink run -c com.portfolio.stockplatform.IcebergAdmin \
  /opt/flink/usrlib/stock-stream-processing-1.0.0.jar inspect
```

To demonstrate an additive schema evolution on Silver, run
`make iceberg-evolve`. It adds the optional `data_quality_status` column
idempotently. The current writer was verified to continue committing its
13-field projection after this optional column was added; incompatible or
required-field changes must be coordinated with the writer first.
