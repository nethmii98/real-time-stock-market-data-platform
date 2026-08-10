# Technology Stack

## Selection Principles

Technologies are selected based on:

- relevance to modern data engineering
- support for batch and streaming workloads
- local reproducibility
- interoperability
- observability
- open table formats
- production-oriented learning value

## Core Technologies

| Layer | Technology | Responsibility | Initial Status |
|---|---|---|---|
| Data source | Alpaca API | Historical and live market data | Live implemented; REST planned |
| Ingestion | Python | API connections and event publishing | Implemented |
| Event streaming | Apache Kafka 4.3.1 | Durable event transport and replay | Implemented |
| Stream processing | Apache Flink 2.2.1 / Java 17 | Event-time transformations | Milestone implementation |
| Object storage | MinIO | S3-compatible local storage | Planned |
| Table format | Apache Iceberg | Analytical tables and metadata | Planned |
| SQL transformation | dbt | Tested analytical models | Planned |
| Batch processing | Apache Spark | Backfills and maintenance | Planned |
| Query engine | Trino | Distributed SQL queries | Planned |
| Orchestration | Apache Airflow | Batch workflow scheduling | Planned |
| Metrics | Prometheus | Metrics collection | Planned |
| Monitoring | Grafana | Operational dashboards | Planned |
| BI | Superset or Power BI | Analytical dashboards | Under evaluation |
| Containers | Docker Compose | Reproducible local development | Implemented for Kafka/Flink |


## Apache Kafka

Kafka separates data producers from downstream processing systems. It provides
durable event storage, partitioned scalability, consumer groups, and replay.

Current responsibilities:

- receive raw trade and quote events
- preserve events for replay
- separate valid, invalid, and late-event streams
- expose consumer-lag metrics

## Apache Flink

Flink is selected for stateful event-time stream processing.

Current responsibilities:

- schema validation
- event deduplication
- watermark generation
- windowed aggregations
- late-event handling
- keyed exactly-once Kafka outputs

Java 17 is used for strong Flink API compatibility and typed stateful operators.
The Kafka connector is `5.0.0-2.2`, matched to Flink 2.2.1. Streaming writes to
Iceberg remain planned for the next milestone.

## Alternatives Considered

| Selected | Alternative | Reason for Initial Choice |
|---|---|---|
| Flink | Spark Structured Streaming | Strong focus on event-time streaming |
| Iceberg | Delta Lake | Engine-neutral open-table ecosystem |
| MinIO | Cloud object storage | Reproducible local environment |
| Trino | Direct Spark SQL | Independent interactive query layer |
| Superset | Power BI | Open-source and container-friendly |
