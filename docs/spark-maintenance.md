# Spark Maintenance and Backfills

## Role and topology

Spark 4.1.3 runs on demand for work that does not belong in continuously
running Flink jobs:

`historical JSONL/Parquet → Spark validation and MERGE → Iceberg Bronze/Silver`

`Iceberg tables → Spark compaction, manifest rewrite, snapshot expiration`

Spark shares the `lakehouse` REST catalog and MinIO warehouse with Flink,
Trino, and dbt. Airflow scheduling is deferred to the next milestone.

## Historical backfill

Input must match the version-1 validated trade contract. JSONL and Parquet are
supported. Invalid records are excluded. Each batch is deduplicated and merged
into both tables by `event_id`, so rerunning the same file does not add rows.

```bash
make spark-backfill INPUT=/opt/spark/fixtures/backfill-trades.jsonl
make spark-backfill INPUT=/opt/spark/fixtures/backfill-trades.jsonl FORMAT=json
```

The repository fixture directory is mounted read-only at
`/opt/spark/fixtures`. Add an explicit read-only Compose mount for other local
datasets rather than embedding them in the image.

## Reconciliation

```bash
make spark-reconcile
```

The job reports row counts, duplicate event IDs, and IDs missing from either
Bronze or Silver. It exits nonzero on any duplicate or mismatch.

## Iceberg maintenance

```bash
make spark-maintain TABLE=silver.stock_trades
```

The job bin-packs data files, rewrites manifests, and expires snapshots within
configured retention bounds. Supported tables are allowlisted.

| Variable | Default | Purpose |
|---|---:|---|
| `SPARK_COMPACTION_TARGET_BYTES` | `134217728` | Target compacted file size |
| `SPARK_SNAPSHOT_RETENTION_HOURS` | `168` | Snapshot age before expiration |
| `SPARK_SNAPSHOT_RETAIN_LAST` | `3` | Minimum snapshots preserved |
| `SPARK_LOG_LEVEL` | `WARN` | Local Spark log verbosity |

Snapshot expiration removes old time-travel history. Review retention before
running maintenance, avoid overlapping maintenance for the same table, and
retain recent snapshots for rollback.

## Rerun and recovery

Backfill commits are atomic Iceberg snapshots. If a job fails, rerun it with
the same input. If only one table committed, `MERGE` skips existing IDs and
completes the missing table. Then run `make spark-reconcile`.

If maintenance fails, inspect snapshots with Trino or `make iceberg-inspect`,
resolve the catalog or storage problem, and rerun one table at a time. Never
delete MinIO objects manually.

## Verification

```bash
make spark-test
make spark-integration-test
```

The integration test backfills the fixture twice, asserts exactly one row per
layer, reconciles Bronze/Silver, and runs compaction plus manifest rewriting
without expiring snapshots.
