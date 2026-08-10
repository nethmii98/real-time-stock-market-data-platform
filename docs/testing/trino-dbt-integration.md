# Trino and dbt Integration Test

Run `make analytics-integration-test` from the repository root. The script
first produces fresh controlled trades through the existing Kafka/Flink/
Iceberg integration path. It then starts Trino, builds the pinned dbt image,
runs connection and freshness checks, builds every model, executes all dbt
tests, and asserts non-empty Silver and Gold relations with a unique Gold
minute grain.

The test covers:

`Kafka → Flink → Iceberg Silver → Trino → dbt → Iceberg Gold → Trino assertions`

The script preserves the local named MinIO volume. Repeated runs therefore add
new controlled source events and replace the full-refresh Gold tables.
