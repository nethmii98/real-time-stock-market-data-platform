# Airflow Orchestration

Airflow 3.3.0 coordinates historical Alpaca extraction, Spark backfills and
maintenance, reconciliation, and dbt Gold refreshes. The local CeleryExecutor
deployment uses PostgreSQL, Redis, an API server, scheduler, DAG processor, and
worker.

```bash
make airflow-up
make airflow-test
make airflow-dags
make airflow-logs
make airflow-integration-test
```

UI: <http://localhost:8083> (`airflow` / `airflow` with example settings).
See `docs/orchestration.md` for DAG parameters, schedules, reruns, and security
limitations.
