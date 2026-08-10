# Project Roadmap

## Phase 0 — Project Foundation

- [x] Define project scope
- [x] Create initial repository structure
- [x] Add system architecture diagram
- [x] Document architectural goals
- [x] Define coding and commit conventions
- [x] Configure environment-variable template
- [ ] Add initial CI checks

## Phase 1 - Local Infrastructure

- [x] Create Docker Compose environment
- [x] Start Kafka and supporting services
- [x] Start MinIO
- [x] Configure networking and persistent volumes
- [x] Add service health checks
- [x] Document local startup and shutdown commands

## Phase 2 — Historical Data Ingestion

- [ ] Connect to the Alpaca historical REST API
- [ ] Implement configuration and secret loading
- [ ] Fetch historical market data
- [ ] Add retries and rate-limit handling
- [ ] Validate source responses
- [ ] Store sample historical data
- [ ] Add unit and integration tests

## Phase 3 — Real-Time Ingestion

- [x] Connect to the Alpaca WebSocket API
- [x] Define the canonical market-event schema
- [x] Publish raw events to Kafka
- [x] Add structured logging
- [ ] Add producer metrics
- [x] Implement reconnection handling
- [x] Test event delivery

## Phase 4 — Flink Stream Processing

- [x] Consume Kafka raw topics
- [x] Validate event schemas
- [x] Deduplicate events
- [x] Assign event-time timestamps
- [x] Configure watermarks
- [x] Implement processing windows
- [ ] Handle late events
- [x] Route invalid events to a dead-letter topic
- [x] Add Flink tests and metrics

## Phase 5 — Iceberg Lakehouse

- [x] Configure the Iceberg REST catalog
- [x] Connect Iceberg to MinIO
- [x] Create Bronze tables
- [x] Create Silver tables
- [x] Define partitioning strategy
- [x] Validate additive schema evolution
- [x] Test snapshot time-travel reads

## Phase 6 — Transformations and Querying

- [x] Connect Trino to Iceberg
- [x] Initialize the dbt project
- [x] Build Gold-layer models
- [x] Add dbt tests
- [x] Add source freshness checks
- [x] Document analytical models

## Phase 7 — Spark Maintenance and Backfills

- [x] Implement historical backfill jobs
- [x] Implement small-file compaction
- [x] Add Iceberg maintenance tasks
- [x] Add data-reconciliation checks
- [x] Document rerun and recovery procedures

## Phase 8 — Airflow Orchestration

- [x] Create historical-ingestion DAG
- [x] Create backfill DAG
- [x] Create maintenance DAG
- [x] Add retries and failure logging
- [x] Add pipeline-level tests

## Phase 9 — Monitoring and Dashboards

- [x] Export application metrics
- [x] Configure Prometheus
- [x] Build Grafana operational dashboards
- [x] Track Kafka consumer lag
- [x] Track processing latency
- [x] Track failed and invalid events
- [x] Build Superset analytical dashboard
- [x] Add data-freshness indicators

## Phase 10 — Production Readiness

- [x] Add end-to-end test runner for all implemented vertical slices
- [x] Add continuous-integration workflow and dependency update checks
- [x] Add controlled performance smoke testing
- [x] Add Kafka/Flink failure-recovery testing
- [x] Improve local secret generation and handling
- [x] Add local deployment, health, verification, and cleanup documentation
- [ ] Record project demonstration
