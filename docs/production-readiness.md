# Production Readiness

This milestone makes the local platform reproducible and reviewable; it does
not claim that a single-host Docker Compose environment is production hosting.

## First-time setup

```bash
make env-init
# Add ALPACA_API_KEY and ALPACA_SECRET_KEY to .env
make platform-up
make flink-submit
make iceberg-submit
make health
```

`make env-init` refuses to overwrite an existing `.env`, generates independent
local service passwords and signing/encryption keys, and restricts the file to
the current user. `.env` remains ignored by Git. Alpaca credentials are never
generated or committed.

## Verification

```bash
python3 -m venv .venv
source .venv/bin/activate
make install
make ci-local
make e2e-test
make performance-smoke
```

CI runs producer lint/tests, Java 17 Flink tests, Python compilation, Compose
validation, shell syntax, and dashboard JSON validation. The end-to-end runner
chains every implemented vertical-slice integration test. The performance
smoke test publishes a configurable controlled burst (`PERF_EVENT_COUNT`,
default 1,000) and reports the minimum observed validated-event rate; it is a
regression signal, not a capacity benchmark.

## Cleanup and recovery

`make cleanup` removes containers and networks while preserving named volumes.
`CONFIRM_DELETE_VOLUMES=yes make cleanup-volumes` permanently removes
Kafka-adjacent state, Iceberg/MinIO objects, Flink checkpoints,
Airflow/Superset metadata, Prometheus history, and Grafana state. Without that
explicit confirmation, the command exits without deleting volumes.

## Dependency inventory

| Component | Version |
|---|---|
| Python | 3.13 |
| Java | 17 |
| Kafka | 4.3.1 |
| Flink | 2.0.1 |
| Iceberg runtime | 1.11.0 |
| MinIO | RELEASE.2025-04-22 |
| Trino | 483 |
| dbt Core / dbt-trino | 1.10.22 / 1.10.2 |
| Spark | 4.1.3 |
| Airflow | 3.3.0 |
| Prometheus / Grafana | 3.5.0 / 13.0.2 |
| Superset | 6.1.0 |

Dependabot checks GitHub Actions, Maven, producer Python, and the Superset base
image monthly. Version changes still require compatibility and integration
testing before merge.

## Remaining production gaps

- Compose services are single-host and mostly single-replica.
- Kafka, Flink control plane, Trino, and the Iceberg REST fixture are not HA.
- Local service traffic is unauthenticated or unencrypted in several places.
- Docker-socket access gives the Airflow worker host-level authority.
- External secret management, Alertmanager routing, backups, restore drills,
  workload-specific capacity tests, Kubernetes, and Terraform remain separate
  future infrastructure work.
