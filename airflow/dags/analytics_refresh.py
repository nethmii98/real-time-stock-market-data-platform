from datetime import datetime

from airflow.sdk import DAG
from airflow.providers.standard.operators.bash import BashOperator

from airflow_dag_common import DBT_RUN, DEFAULT_ARGS, docker_task


with DAG(
    dag_id="dbt_analytics_refresh",
    description="Validate source freshness and rebuild tested Gold models",
    schedule="15 * * * *",
    start_date=datetime(2026, 1, 1),
    catchup=False,
    max_active_runs=1,
    default_args=DEFAULT_ARGS,
    tags=["dbt", "gold", "analytics"],
) as dag:
    freshness = BashOperator(
        task_id="check_source_freshness",
        bash_command=docker_task(f"{DBT_RUN} source freshness"),
    )
    build = BashOperator(
        task_id="build_and_test_gold",
        bash_command=docker_task(f"{DBT_RUN} build"),
    )
    freshness >> build
