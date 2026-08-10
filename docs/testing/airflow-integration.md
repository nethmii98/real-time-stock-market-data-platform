# Airflow Integration Test

Run `make airflow-integration-test` from the repository root. The test builds
the pinned image, migrates PostgreSQL metadata, creates the local administrator,
starts the Airflow 3 control plane, waits for API health, runs six DAG/extractor
tests, checks import errors, and verifies scheduler discovery of all three DAGs.

The test does not call Alpaca because credentials are not stored in the
repository. To verify the live historical workflow, copy `.env.example` to
`.env`, provide credentials, run `make airflow-up`, and manually trigger
`historical_stock_backfill` for a short market-open interval. Confirm that
extraction, Spark backfill, reconciliation, and dbt tasks all succeed.
