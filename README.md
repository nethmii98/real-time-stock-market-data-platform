# Real-Time Stock Market Data Platform

A production style data engineering platform for ingesting, processing,
storing, transforming, querying and visualizing stock market data.

The project uses Alpaca market data, Kafka, Apache Flink, Apache Iceberg,
MinIO, dbt, Spark, Trino, Airflow, Prometheus, Grafana and BI tools.

> Project status: Phase 1 completed - real-time market data producer and local Kafka infrastructure are operational.

## Project Overview

This project aims to build a production-style stock market data platform.

### Currently implemented

- Real-time market data ingestion from Alpaca
- Kafka event streaming
- Docker-based Kafka infrastructure
- Environment configuration with Pydantic Settings
- Local development workflow using Make

### Planned

- Apache Flink stream processing
- Apache Iceberg lakehouse
- MinIO object storage
- Apache Spark
- dbt
- Trino
- Airflow
- Prometheus & Grafana
- BI dashboards

## Architecture

![System architecture](architecture/diagrams/system-overview.png)

Detailed documentation is available in
[docs/architecture.md](docs/architecture.md).

## Implementation Status

| Component | Status |
|---|---|
| Project architecture | Completed |
| Local infrastructure | Completed |
| Kafka | Completed |
| Alpaca Producer | Completed |
| Environment Configuration | Completed |
| Producer Testing | Completed |
| Historical ingestion | Planned |
| Real-time ingestion | Planned |
| Kafka streaming | Planned |
| Flink processing | Planned |
| Iceberg lakehouse | Planned |
| dbt transformations | Planned |
| Spark maintenance | Planned |
| Trino querying | Planned |
| Airflow orchestration | Planned |
| Monitoring | Planned |
| Dashboards | Planned |

## Repository Structure

## Getting Started

## Configuration

## Data Flow

## Roadmap

## Testing Strategy

## Documentation

## License

## Getting Started

The project is currently in its architecture and planning phase.
Local environment setup instructions will be added with the first
infrastructure milestone.

