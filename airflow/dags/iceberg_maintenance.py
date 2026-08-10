from datetime import datetime

from airflow.sdk import DAG
from airflow.providers.standard.operators.bash import BashOperator

from airflow_dag_common import DEFAULT_ARGS, SPARK_RUN, docker_task


with DAG(
    dag_id="iceberg_table_maintenance",
    description="Compact files, rewrite manifests, expire snapshots, and reconcile",
    schedule="0 3 * * *",
    start_date=datetime(2026, 1, 1),
    catchup=False,
    max_active_runs=1,
    default_args=DEFAULT_ARGS,
    tags=["spark", "iceberg", "maintenance"],
) as dag:
    previous = None
    for table in ("bronze.stock_trades", "silver.stock_trades"):
        task = BashOperator(
            task_id=f"maintain_{table.replace('.', '_')}",
            bash_command=docker_task(
                f"{SPARK_RUN} /opt/spark/jobs/maintenance.py --table {table}"
            ),
        )
        if previous:
            previous >> task
        previous = task

    reconcile = BashOperator(
        task_id="reconcile_after_maintenance",
        bash_command=docker_task(f"{SPARK_RUN} /opt/spark/jobs/reconcile.py"),
    )
    previous >> reconcile
