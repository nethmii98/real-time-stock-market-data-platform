# Stock Market Analytics Dashboard

Apache Superset 6.1.0 is the implemented BI layer. It queries only dbt Gold
models through Trino, preserving the platform's SQL access boundary.

```bash
make superset-up
make superset-bootstrap
make superset-test
```

Open <http://localhost:8088> and sign in with the example `admin` / `admin`
credentials. Change all example secrets outside version control.

## Dashboard purpose

`Stock Market Analytics` answers four initial questions:

- How many trades are represented in the analytical data?
- Which symbols have the highest traded volume?
- How do closing price and VWAP change by event-time minute and symbol?
- What are the per-symbol volume, price range, VWAP, and latest-trade values?

The dashboard is created idempotently through Superset's REST API. Its Trino
connection, two physical datasets, four charts, published state, and layout are
therefore reproducible rather than manual UI-only state.

![Superset stock market dashboard](../architecture/images/superset-stock-market-dashboard.jpg)

## Verification

`make superset-test` validates Compose, starts and initializes Superset, rebuilds
and tests dbt Gold models, reruns the idempotent bootstrap, checks health, and
asserts one dashboard, four charts, and non-empty Gold data.
