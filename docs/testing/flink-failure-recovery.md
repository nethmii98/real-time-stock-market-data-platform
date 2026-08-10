# Flink Failure-Recovery Test

This manual test verifies checkpoints, TaskManager recovery, continued processing,
and restoration of the 24-hour event-id deduplication state.

1. Run `make flink-build && make up && make flink-submit`.
2. Open <http://localhost:8081>, select the job, and wait for at least one completed checkpoint.
3. Publish a valid event with a unique `event_id` to `market.stock.trades.v1`; confirm one matching record in the validated topic.
4. Run `docker stop stock-platform-flink-taskmanager` and confirm the job enters a restarting/degraded state.
5. Run `docker start stock-platform-flink-taskmanager`; confirm the job returns to RUNNING and reports restoration from a checkpoint.
6. Republish the exact first event and publish a second event with a new `event_id`.
7. Confirm the duplicate does not produce another validated record, while the new event does.
8. Check TaskManager metrics/logs for an increment of `duplicate_events` and confirm subsequent checkpoints succeed.

The named `flink-checkpoints` Docker volume is mounted by both Flink services at
`/opt/flink/checkpoints`, so it survives a TaskManager container restart. `make down`
preserves it; `docker compose ... down -v` intentionally removes it.

Limitations: this is a local single-TaskManager recovery exercise, not a Kafka broker
failure or multi-node high-availability test. Exactly-once Kafka output becomes visible
only after a successful checkpoint commits the sink transactions.
