# Airflow Orchestration

## Local architecture

Airflow 3.3.0 runs with CeleryExecutor and separate API server, scheduler, DAG
processor, worker, PostgreSQL metadata database, and Redis broker. The services
are isolated behind the `orchestration` Compose profile. The UI is exposed at
<http://localhost:8083> so it does not conflict with Kafka UI.

```bash
make airflow-up
make airflow-dags
make airflow-logs
make airflow-down
```

The example login is `airflow` / `airflow`. Set strong local values for
`AIRFLOW_ADMIN_PASSWORD`, `AIRFLOW_FERNET_KEY`, and `AIRFLOW_JWT_SECRET` outside
version control.

## DAGs

| DAG | Schedule | Purpose |
|---|---|---|
| `historical_stock_backfill` | Manual | Fetch Alpaca trades, Spark MERGE, reconcile, refresh Gold |
| `iceberg_table_maintenance` | Daily 03:00 UTC | Compact Bronze/Silver, rewrite manifests, expire snapshots, reconcile |
| `dbt_analytics_refresh` | Hourly at :15 UTC | Check Silver freshness and build/test Gold |

Every DAG disables catchup and limits itself to one active run. Tasks retry
twice with five-minute delays, enforce a two-hour execution timeout, and emit a
structured failure log containing DAG, task, run, try number, and log URL.

## Historical backfill

Trigger `historical_stock_backfill` with parameters such as:

```json
{
  "symbols": "AAPL,MSFT",
  "start": "2026-01-02T14:30:00Z",
  "end": "2026-01-02T14:35:00Z"
}
```

The extractor uses Alpaca Historical REST credentials from environment
variables and writes canonical JSONL to a shared Airflow data volume. Spark
reads that volume and performs the existing event-ID-idempotent Bronze/Silver
backfill. Reconciliation must pass before dbt Gold models run.

Rerunning the same interval is safe because source events have deterministic
IDs and Spark uses `MERGE` by `event_id`. A request returning no trades fails
instead of silently producing an empty successful run.

## Maintenance and recovery

Maintenance tables are serialized to avoid concurrent rewrites. Snapshot
retention remains controlled by the Spark environment settings. If a task
fails after a table commit, clear the failed Airflow task and rerun from that
point; Iceberg commits are atomic and backfills are idempotent. Run
`make spark-reconcile` before manually marking a failed run successful.

## Local security boundary

The Airflow worker mounts the Docker socket so it can launch the prebuilt Spark
and dbt job images on the platform Docker network. The image, network, and
shared-data volume names are configurable through `.env.example`; their
defaults match this repository's Compose project. Docker-socket access is
effectively host-level access
and is acceptable only for this local portfolio environment. A production
deployment should use isolated workers or Kubernetes workloads with scoped
service accounts instead of mounting the host socket.

## Verification

```bash
make airflow-test
make airflow-integration-test
```

The integration test validates metadata migration, API health, scheduler/DAG
processor/worker startup, DAG imports, topology, retry settings, and scheduler
discovery. A live historical run additionally requires valid Alpaca credentials
and market data in the requested interval.
