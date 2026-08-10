# Spark Maintenance and Backfills

Spark 4.1.3 uses the existing Iceberg 1.11.0 REST catalog and MinIO warehouse.
It runs as an on-demand Docker Compose tool rather than an always-on daemon.

Jobs:

- `backfill.py`: validates JSONL/Parquet trades and idempotently merges them into Bronze and Silver by `event_id`.
- `reconcile.py`: fails on duplicate IDs or divergence between Bronze and Silver.
- `maintenance.py`: compacts data files, rewrites manifests, and expires snapshots within configured retention bounds.

Run all commands from the repository root. See `docs/spark-maintenance.md` for
configuration, examples, recovery, and operational safeguards.
