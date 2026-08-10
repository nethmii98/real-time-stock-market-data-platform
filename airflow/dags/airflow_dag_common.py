from datetime import timedelta
import logging


PROJECT_ROOT = "/opt/stock-platform"
SPARK_RUN = (
    "docker run --rm --network ${PLATFORM_DOCKER_NETWORK:-docker_default} "
    "-e MINIO_ROOT_USER -e MINIO_ROOT_PASSWORD "
    "-e SPARK_ICEBERG_CATALOG -e SPARK_ICEBERG_CATALOG_URI "
    "-e SPARK_ICEBERG_WAREHOUSE -e SPARK_S3_ENDPOINT -e SPARK_S3_REGION "
    "-e SPARK_COMPACTION_TARGET_BYTES -e SPARK_SNAPSHOT_RETENTION_HOURS "
    "-e SPARK_SNAPSHOT_RETAIN_LAST -e SPARK_LOG_LEVEL "
    "-v ${AIRFLOW_DATA_VOLUME:-docker_airflow-data}:/opt/airflow/data:ro "
    "${SPARK_IMAGE_NAME:-docker-spark}"
)
DBT_RUN = (
    "docker run --rm --network ${PLATFORM_DOCKER_NETWORK:-docker_default} "
    "-e DBT_PROFILES_DIR=/usr/app -e DBT_TRINO_HOST -e DBT_TRINO_PORT "
    "-e DBT_TRINO_CATALOG -e DBT_TRINO_SCHEMA -e DBT_TRINO_USER "
    "${DBT_IMAGE_NAME:-docker-dbt}"
)


def log_task_failure(context) -> None:
    task_instance = context["task_instance"]
    logging.getLogger(__name__).error(
        "Airflow task failed dag_id=%s task_id=%s run_id=%s try=%s log_url=%s",
        task_instance.dag_id,
        task_instance.task_id,
        task_instance.run_id,
        task_instance.try_number,
        task_instance.log_url,
    )


DEFAULT_ARGS = {
    "owner": "data-platform",
    "retries": 2,
    "retry_delay": timedelta(minutes=5),
    "execution_timeout": timedelta(hours=2),
    "on_failure_callback": log_task_failure,
}


def docker_task(command: str) -> str:
    return f"cd {PROJECT_ROOT} && {command}"
