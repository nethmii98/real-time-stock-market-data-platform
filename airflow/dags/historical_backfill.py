from datetime import datetime

from airflow.sdk import DAG, Param
from airflow.providers.standard.operators.bash import BashOperator

from airflow_dag_common import DBT_RUN, DEFAULT_ARGS, PROJECT_ROOT, SPARK_RUN, docker_task


OUTPUT = "/opt/airflow/data/trades-{{ ts_nodash }}.jsonl"

with DAG(
    dag_id="historical_stock_backfill",
    description="Fetch Alpaca historical trades and idempotently backfill Iceberg",
    schedule=None,
    start_date=datetime(2026, 1, 1),
    catchup=False,
    max_active_runs=1,
    default_args=DEFAULT_ARGS,
    params={
        "symbols": Param("AAPL,MSFT", type="string"),
        "start": Param("2026-01-02T14:30:00Z", type="string", format="date-time"),
        "end": Param("2026-01-02T14:35:00Z", type="string", format="date-time"),
    },
    tags=["historical", "alpaca", "iceberg"],
) as dag:
    extract = BashOperator(
        task_id="extract_historical_trades",
        bash_command=(
            f"python {PROJECT_ROOT}/airflow/include/historical_extract.py "
            "--symbols '{{ params.symbols }}' --start '{{ params.start }}' "
            f"--end '{{{{ params.end }}}}' --output '{OUTPUT}'"
        ),
        append_env=True,
    )
    backfill = BashOperator(
        task_id="spark_backfill",
        bash_command=docker_task(
            f"{SPARK_RUN} "
            f"/opt/spark/jobs/backfill.py --input '{OUTPUT}' --format json"
        ),
    )
    reconcile = BashOperator(
        task_id="reconcile_lakehouse",
        bash_command=docker_task(f"{SPARK_RUN} /opt/spark/jobs/reconcile.py"),
    )
    refresh_gold = BashOperator(
        task_id="refresh_dbt_gold",
        bash_command=docker_task(f"{DBT_RUN} build"),
    )

    extract >> backfill >> reconcile >> refresh_gold
