# Observability

Prometheus scrapes Kafka consumer lag, Flink runtime/checkpoint metrics, Trino
queries, Airflow task metrics, producer counters, and a custom Silver
data-freshness gauge. Grafana provisions Prometheus and the `Stock Platform
Overview` dashboard from version-controlled files.

```bash
make observability-up
make observability-test
make observability-logs
make observability-down
```

Prometheus is at <http://localhost:9090>. Grafana is at
<http://localhost:3000> (`admin` / `admin` by default); change the example
password outside version control.

The dashboard covers target health, consumer lag, Flink records per second and
checkpoint failures, Airflow task outcomes, Trino activity, and Silver data
freshness. The producer target is expected at `host.docker.internal:8000` and
correctly appears down whenever the locally run producer is stopped.

Initial alert rules detect unavailable scrape targets, consumer lag over 1,000
records, failed Flink checkpoints, and Silver data older than 15 minutes.
Alertmanager notification routing is intentionally deferred.

`make observability-test` checks Compose, readiness, alert-rule loading,
exporter discovery, and dashboard provisioning.

After first enabling the Flink reporter, recreate the Flink containers and
resubmit the jobs so ports `9249` are opened with the new configuration.
