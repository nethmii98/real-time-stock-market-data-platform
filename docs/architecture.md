# Platform Architecture

## 1. Purpose

This document describes the planned architecture of the real-time stock
market data platform.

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
watermarking, windowed calculations and late-event handling.

### Apache Iceberg on MinIO

Stores versioned analytical datasets in the Bronze, Silver and Gold layers.

### dbt

Builds tested and documented SQL transformations for analytical datasets.

### Apache Spark

Handles large backfills, compaction, file optimization and maintenance jobs.

### Trino

Provides distributed SQL access to Iceberg tables.

### Apache Superset or Power BI

Presents analytical datasets through reports and dashboards.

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
→ Iceberg
→ dbt
→ Trino
→ dashboard

### Historical and Backfill Flow

Airflow
→ Alpaca REST API
→ ingestion or batch job
→ Iceberg Bronze
→ Spark or dbt
→ Silver and Gold tables
→ Trino

## 6. Event-Time Processing

## 7. Deduplication Strategy

## 8. Late-Event Handling

## 9. Kafka Topic Strategy

## 10. Table and Partition Strategy

## 11. Failure Recovery and Replay

## 12. Observability

## 13. Security and Secret Management

## 14. Current Limitations

## 15. Future Architecture Decisions

> Decision pending: The final dashboard technology will be selected after
> evaluating Superset and Power BI during the analytics milestone.