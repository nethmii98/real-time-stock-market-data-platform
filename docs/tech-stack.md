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
| Stream processing | Apache Flink 2.0.1 / Java 17 | Event-time transformations and lakehouse writes | Implemented |
| Object storage | MinIO RELEASE.2025-04-22 | S3-compatible local storage | Implemented |
| Table format | Apache Iceberg 1.11.0 | Versioned Bronze/Silver tables | Implemented |
| Catalog | Iceberg REST fixture 1.10.1 | Local table metadata catalog | Implemented |
| SQL transformation | dbt Core 1.10.22 + dbt-trino 1.10.2 | Tested analytical models | Implemented |
| Batch processing | Apache Spark 4.1.3 | Backfills and Iceberg maintenance | Implemented locally |
| Query engine | Trino 483 | Iceberg SQL and dbt execution | Implemented locally |
| Orchestration | Apache Airflow 3.3.0 | Batch workflow scheduling and retries | Implemented locally |
| Metrics | Prometheus 3.5.0 | Metrics collection and alert evaluation | Implemented locally |
| Monitoring | Grafana 13.0.2 | Provisioned operational dashboards | Implemented locally |
| BI | Apache Superset 6.1.0 | Trino-backed analytical dashboards | Implemented locally |
| Containers | Docker Compose | Reproducible local development | Implemented for the full local stack |
| CI | GitHub Actions | Repeatable Python, Java, Compose, shell, and dashboard checks | Implemented |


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
Flink is pinned to 2.0.1 with Kafka connector `4.0.1-2.0` because Iceberg 1.11.0
publishes a Flink 2.0 runtime but no Flink 2.2 runtime. This compatible version
set supports the validated Kafka slice and checkpoint-coordinated Iceberg
writes.

## Apache Iceberg and MinIO

Iceberg supplies schemas, hidden partition transforms, atomic snapshots,
schema evolution, and time-travel semantics without coupling storage to one
query engine. The local REST catalog separates catalog operations from Flink,
and MinIO persists table metadata, manifests, and Parquet files in the
`warehouse` bucket. Trino and Spark will reuse these open tables in later
milestones.

## Trino and dbt

Trino 483 uses the Iceberg REST catalog and its native S3 filesystem to read
and write MinIO-backed format-version-2 tables. It is the SQL boundary for
analytics clients, preventing dbt from depending directly on storage details.

dbt Core 1.10.22 and dbt-trino 1.10.2 are pinned in a dedicated container.
dbt supplies dependency-aware SQL transformations, source freshness checks,
schema tests, singular business-rule tests, and model documentation. Gold
models are full-refresh Iceberg tables in this milestone; orchestration and
incremental scheduling remain later work.

## Apache Spark

Spark 4.1.3 with Scala 2.13 uses Iceberg's matching 4.1 runtime at version
1.11.0. It runs on demand in local mode for historical merges, cross-layer
reconciliation, data-file compaction, manifest rewrites, and bounded snapshot
expiration. These table operations remain separate from Flink's
latency-sensitive streaming jobs.

## Apache Airflow

Airflow 3.3.0 uses CeleryExecutor with PostgreSQL and Redis, plus separate API
server, scheduler, DAG processor, and worker services. It coordinates Alpaca
Historical REST extraction, Spark backfills and maintenance, reconciliation,
and dbt execution. The custom image pins the Standard provider 1.16.0 and
alpaca-py 0.43.5 rather than installing dependencies at container startup.

## Prometheus and Grafana

Prometheus uses pull-based exporters for Kafka, Flink, Trino, Airflow, the
producer, and Silver freshness. Grafana is provisioned from version-controlled
datasource and dashboard definitions. Alert rules are evaluated locally;
notification routing is not yet configured.

## Apache Superset

Superset 6.1.0 is selected over Power BI for a reproducible, open-source,
container-native portfolio environment. Its Trino SQLAlchemy connection exposes
only dbt Gold tables to dashboard consumers. Dashboard metadata persists in a
dedicated PostgreSQL database and is bootstrapped idempotently through the API.

## Production-readiness Tooling

GitHub Actions mirrors the repository's core Python, Maven, Compose, shell, and
dashboard-definition checks. Dependabot proposes monthly dependency updates.
Repository scripts generate ignored local secrets, probe service health, chain
vertical-slice integration tests, run a controlled Kafka/Flink throughput
smoke check, and clean up the stack without deleting volumes by default. Exact
local versions and operational boundaries are recorded in
[production-readiness.md](production-readiness.md).

## Alternatives Considered

| Selected | Alternative | Reason for Initial Choice |
|---|---|---|
| Flink | Spark Structured Streaming | Strong focus on event-time streaming |
| Iceberg | Delta Lake | Engine-neutral open-table ecosystem |
| MinIO | Cloud object storage | Reproducible local environment |
| Trino | Direct Spark SQL | Independent interactive query layer |
| Superset | Power BI | Open-source and container-friendly |
