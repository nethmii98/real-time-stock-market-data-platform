# Iceberg Lakehouse

## Current flow

The `IcebergLakehouseJob` consumes the validated Kafka topic with consumer
group `iceberg-lakehouse-writer-v1`. A completed Flink checkpoint commits the
same validated trade batch atomically to two Iceberg format-version-2 tables.
The REST catalog runs at `iceberg-rest:8181`; table metadata and Parquet files
live in MinIO under `s3://warehouse/iceberg`.

## Tables

| Table | Purpose | Partition spec |
|---|---|---|
| `bronze.stock_trades` | Ingestion-oriented persisted validated trades | `day(ingested_at)` |
| `silver.stock_trades` | Event-time-oriented clean trade base | `day(source_timestamp)`, `bucket(16, symbol)` |

Both tables contain `event_id`, `event_type`, `symbol`, `price`, `size`,
`exchange`, `source_timestamp`, `ingested_at`, `processed_at`, `source`,
`feed`, `schema_version`, and `lakehouse_written_at`. Prices and sizes use
`decimal(18,6)`; timestamps retain UTC instant semantics.

Bronze and Silver intentionally share the validated schema in this first
vertical slice. The distinct partition specs establish layer intent while
avoiding transformations whose business rules have not yet been defined.

## Snapshots and time travel

Run the inspector through Flink so its provided runtime dependencies are on the
classpath:

```bash
docker exec stock-platform-flink-jobmanager flink run \
  -c com.portfolio.stockplatform.IcebergAdmin \
  /opt/flink/usrlib/stock-stream-processing-1.0.0.jar inspect
```

It prints every snapshot ID, commit time, and the row count obtained by reading
that exact snapshot.

## Schema evolution

The admin command demonstrates an idempotent additive evolution by adding the
optional `data_quality_status` field to Silver:

```bash
docker exec stock-platform-flink-jobmanager flink run \
  -c com.portfolio.stockplatform.IcebergAdmin \
  /opt/flink/usrlib/stock-stream-processing-1.0.0.jar evolve
```

Additive optional fields preserve existing files. Production schema changes
must still be coordinated with every writer and reader before deployment.

## Query and transformation layer

Trino registers this warehouse as catalog `lakehouse` and exposes Bronze,
Silver, and Gold schemas over SQL. dbt reads Silver through Trino and writes
Gold Iceberg tables back through the same REST catalog. See
`docs/analytics.md` for models, tests, and commands.

## Backfills and maintenance

Spark shares the REST catalog and performs idempotent event-ID backfills into
Bronze/Silver, reconciliation, small-file compaction, manifest rewriting, and
bounded snapshot expiration. See `docs/spark-maintenance.md` for safeguards and
rerun procedures.
