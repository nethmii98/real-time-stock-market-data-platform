# Spark Integration Test

Run `make spark-integration-test` from the repository root. Docker must be
running with enough memory for the existing Kafka/Flink stack and local Spark.

The script establishes controlled Iceberg data, runs Spark unit tests, starts
Trino for independent assertions, executes the same backfill twice, verifies
one event per layer, reconciles Bronze/Silver, and compacts Silver files plus
manifests. Snapshot expiration is deliberately skipped so testing does not
remove local time-travel history.
