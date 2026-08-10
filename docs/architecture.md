# Platform Architecture

## 1. Purpose

This document describes the implemented ingestion, Flink processing,
Iceberg/MinIO lakehouse, and Trino/dbt analytics slices plus the remaining
planned architecture.

The platform is designed to support both historical and live market data,
event-time stream processing, lakehouse storage, analytical transformations,
interactive SQL queries, orchestration, and observability.

## 2. Architectural Goals

- process real-time stock market events
- support historical backfills
- handle duplicate, invalid, late and out-of-order events
- separate raw, cleaned and business-ready datasets
- make data queryable through standard SQL
- provide reproducible local infrastructure
- monitor platform reliability and data freshness
- support component failure and event replay

## 3. Component Responsibilities

### Alpaca Historical REST API

Provides historical market data for initial loads, recovery, testing,
and backfill workflows.

### Alpaca WebSocket API

Provides live market data events for the streaming pipeline.

### Python Ingestion Service

Connects to Alpaca APIs, normalizes incoming messages, attaches ingestion
metadata and publishes events to Kafka.

### Apache Kafka

Acts as the durable event-streaming layer between ingestion and processing.

### Apache Flink

Performs schema validation, deduplication, event-time processing,
watermarking, windowed calculations, and streaming writes of validated trades
to Iceberg.

### Apache Iceberg on MinIO

MinIO provides persistent S3-compatible object storage. An Iceberg REST catalog
tracks namespaces, table metadata, and snapshots. Bronze and Silver trade
tables are implemented; Gold remains planned.

### dbt

Builds a stable staging projection and tested Gold analytical tables through
Trino. It currently produces one-minute stock metrics and per-symbol summaries.

### Apache Spark

Runs on demand for idempotent historical backfills, Bronze/Silver
reconciliation, small-file compaction, manifest rewrites, and bounded snapshot
expiration. Local execution uses one container in Spark local mode.

### Apache Airflow

Coordinates manual historical extraction/backfills, daily Iceberg maintenance,
and hourly dbt refreshes. The implemented local control plane separates API,
scheduling, DAG parsing, and Celery task execution, backed by PostgreSQL and
Redis.

### Trino

Provides SQL read/write access to Iceberg through the REST catalog and native
MinIO-compatible S3 filesystem. The local single-node coordinator is exposed on
host port 8082.

### Apache Superset

Provides the implemented `Stock Market Analytics` dashboard over Trino and dbt
Gold models. Superset metadata persists in PostgreSQL, while the Trino
connection, datasets, charts, and dashboard layout are provisioned through a
version-controlled API bootstrap.

### Apache Airflow

Orchestrates historical ingestion, backfills, maintenance and data-quality
workflows.

### Prometheus and Grafana

Collect and visualize infrastructure, application, pipeline and data
freshness metrics.

## 4. Lakehouse Layers

### Bronze

Immutable or minimally processed market events.

Examples:

- raw trades
- raw quotes
- ingestion metadata
- source payloads
- rejected-event references

### Silver

Validated, deduplicated, normalized and enriched market data.

Examples:

- cleaned trades
- cleaned quotes
- standardized timestamps
- derived event identifiers
- data-quality indicators

### Gold

Business-ready aggregates and analytical models.

Examples:

- minute-level OHLCV
- daily trading summaries
- volume metrics
- volatility metrics
- dashboard-ready datasets

## 5. Data Flows

### Real-Time Flow

Alpaca WebSocket
→ Python ingestion service
→ Kafka
→ Flink
→ validated, invalid, and one-minute metric Kafka topics
→ Flink lakehouse writer
→ Iceberg REST catalog
→ Bronze and Silver Iceberg tables on MinIO

→ Trino
→ dbt staging view and Gold Iceberg tables

The dashboard segment remains planned.

### Historical and Backfill Flow

Airflow
→ Alpaca REST API
→ ingestion or batch job
→ Iceberg Bronze
→ Spark or dbt
→ Silver and Gold tables
→ Trino

The implemented Airflow slice extracts Alpaca Historical REST trades into the
version-1 JSONL contract, uses Spark `MERGE` by `event_id` into Bronze and
Silver, reconciles the layers, and refreshes dbt Gold models.

### Analytics Flow

`silver.stock_trades` → Trino Iceberg connector →
`silver_analytics.stg_stock_trades` → dbt →
`gold.gold_stock_metrics_1m` and `gold.gold_symbol_summary`.

The Gold minute model calculates open and close with `min_by`/`max_by` over
source timestamps and deterministic event-ID tie-breaking. It also calculates
trade count, volume, high, low, arithmetic average, and VWAP.

## 6. Event-Time Processing

Validated trades receive timestamps from `source_timestamp`. A bounded
out-of-orderness watermark allows ten seconds of disorder, and Kafka
partitions idle for 30 seconds stop holding back the global watermark.
One-minute tumbling event-time windows calculate trade count, volume, OHLC,
arithmetic average, and VWAP. Open and close use the earliest and latest source
timestamps, so arrival order does not change them. Events beyond the watermark
are dropped by the current window operator; a dedicated late-events topic is a
future refinement.

## 7. Deduplication Strategy

The stream is keyed by deterministic `event_id`. Flink keyed value state keeps
seen IDs for 24 hours and discards duplicates while incrementing the
`duplicate_events` operator counter.

## 8. Late-Event Handling

## 9. Kafka Topic Strategy

The raw, validated, invalid/DLQ, and one-minute metric topics are versioned as
`v1`. Validated and metric records retain the symbol key. DLQ records use a
safely parsed symbol or the stable `unknown` fallback.

## 10. Table and Partition Strategy

Both implemented tables use Iceberg format version 2 and Parquet data files.
`bronze.stock_trades` is partitioned by ingestion day to preserve an
ingestion-oriented record. `silver.stock_trades` is partitioned by source-event
day and a 16-bucket symbol transform to support common time/symbol access
patterns without creating one partition per symbol. Both currently contain the
validated trade schema and a `lakehouse_written_at` audit timestamp. See
`docs/lakehouse.md` for the field-level layout.

## 11. Failure Recovery and Replay

Exactly-once checkpoints run every 10 seconds with a 60-second timeout, a
five-second minimum pause, and one concurrent checkpoint. Kafka sinks use
transactions, while checkpoint state is stored on a named Docker volume shared
by JobManager and TaskManager. The fixed-delay restart strategy attempts three
restarts at ten-second intervals. See `docs/testing/flink-failure-recovery.md`.
The separate Iceberg writer also checkpoints every 10 seconds. Iceberg commits
data files on successful Flink checkpoints, producing atomic table snapshots;
the Kafka consumer offsets and pending files are restored together after a
failure.

## 12. Observability

Prometheus collects Kafka lag, Flink throughput and checkpoints, producer,
Airflow, Trino, and Silver freshness metrics. Grafana visualizes platform health
from a provisioned dashboard. Initial rules alert on scrape failures, excessive
lag, checkpoint failures, and stale data.

## 13. Security and Secret Management

`.env.example` contains names and non-sensitive placeholders only. `make
env-init` creates an ignored, user-readable `.env` and generates independent
local database passwords plus signing/encryption keys; Alpaca credentials must
still be supplied by the developer. Compose reads these values at runtime.
External secret stores and transport encryption remain production deployment
concerns.

Health probes cover each platform boundary, and a unified end-to-end runner
chains the independently reproducible vertical-slice tests. Cleanup preserves
named volumes unless the operator supplies an explicit destructive
confirmation.

## 14. Current Limitations

- Gold currently contains two batch-refreshed models; incremental models and
  broader analytical domains remain future refinements.
- Bronze and Silver currently store the same validated trade columns; richer
  Silver-only cleansing/enrichment is deferred until its rules are defined.
- The local REST catalog fixture is development infrastructure, not a
  production HA catalog.
- Trino is a single local coordinator rather than a distributed cluster.
- Spark runs locally on demand rather than as a distributed cluster.
- The local Airflow worker mounts the Docker socket; production isolation and
  external secret management remain future work.
- Local Flink uses one JobManager and one TaskManager, not HA control plane.
- Late events beyond the watermark are not yet emitted to a dedicated topic.
- Local Kafka has replication factor one.
- Alerts have no external notification routing in the local environment.
- Superset uses example local credentials and a single web service rather than
  a production cache, async worker, or high-availability deployment.

## 15. Architecture Decisions

> Decision: Apache Superset is the local BI layer because it is open-source,
> container-native, and connects cleanly to the existing Trino SQL boundary.
