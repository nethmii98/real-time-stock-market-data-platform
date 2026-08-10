COMPOSE_FILE := infrastructure/docker/docker-compose.yml
PYTHON := python
FLINK_JAR_NAME := stock-stream-processing-1.0.0.jar

.PHONY: install up down restart logs ps topics consume run test lint format check flink-build flink-test flink-submit flink-jobs flink-logs flink-integration-test iceberg-submit iceberg-inspect iceberg-evolve iceberg-logs iceberg-integration-test minio-logs trino-up trino-query trino-logs dbt-build dbt-test dbt-debug dbt-source-freshness analytics-integration-test spark-build spark-test spark-backfill spark-reconcile spark-maintain spark-integration-test airflow-build airflow-init airflow-up airflow-down airflow-test airflow-dags airflow-logs airflow-integration-test observability-up observability-down observability-logs observability-test superset-build superset-up superset-bootstrap superset-down superset-logs superset-test platform-up env-init health e2e-test performance-smoke cleanup cleanup-volumes ci-local

install:
	$(PYTHON) -m pip install -r producer/requirements.txt

up:
	docker compose -f $(COMPOSE_FILE) up -d

platform-up: up airflow-up observability-up superset-up

down:
	docker compose -f $(COMPOSE_FILE) down

restart:
	docker compose -f $(COMPOSE_FILE) restart

logs:
	docker compose -f $(COMPOSE_FILE) logs -f

ps:
	docker compose -f $(COMPOSE_FILE) ps

topics:
	docker exec stock-platform-kafka \
		/opt/kafka/bin/kafka-topics.sh \
		--bootstrap-server localhost:29092 \
		--list

consume:
	docker exec -it stock-platform-kafka \
		/opt/kafka/bin/kafka-console-consumer.sh \
		--bootstrap-server localhost:29092 \
		--topic market.stock.trades.v1 \
		--from-beginning \
		--property print.key=true \
		--property key.separator=" | "

run:
	$(PYTHON) -m producer.src.main

test:
	pytest producer/tests -v --cov=producer.src --cov-report=term-missing

lint:
	ruff check producer

format:
	ruff format producer

check: lint test

flink-build:
	cd flink && mvn clean package

flink-submit: flink-build
	docker exec stock-platform-flink-jobmanager \
		flink run \
		-d \
		-c com.portfolio.stockplatform.StockStreamingJob \
		/opt/flink/usrlib/$(FLINK_JAR_NAME)

flink-jobs:
	docker exec stock-platform-flink-jobmanager flink list

flink-logs:
	docker compose -f $(COMPOSE_FILE) logs -f \
		flink-jobmanager flink-taskmanager

flink-test:
	cd flink && mvn test

flink-integration-test: flink-build
	./flink/scripts/integration-test.sh

iceberg-submit: flink-build
	docker exec stock-platform-flink-jobmanager \
		flink run -d \
		-c com.portfolio.stockplatform.IcebergLakehouseJob \
		/opt/flink/usrlib/$(FLINK_JAR_NAME)

iceberg-inspect:
	docker exec stock-platform-flink-jobmanager \
		flink run -c com.portfolio.stockplatform.IcebergAdmin \
		/opt/flink/usrlib/$(FLINK_JAR_NAME) inspect

iceberg-evolve:
	docker exec stock-platform-flink-jobmanager \
		flink run -c com.portfolio.stockplatform.IcebergAdmin \
		/opt/flink/usrlib/$(FLINK_JAR_NAME) evolve

iceberg-logs:
	docker compose -f $(COMPOSE_FILE) logs -f \
		flink-jobmanager flink-taskmanager iceberg-rest minio

minio-logs:
	docker compose -f $(COMPOSE_FILE) logs -f minio

iceberg-integration-test: flink-build
	./flink/scripts/iceberg-integration-test.sh

trino-up:
	docker compose -f $(COMPOSE_FILE) up -d trino

trino-query:
	docker exec stock-platform-trino trino --execute "$(SQL)"

trino-logs:
	docker compose -f $(COMPOSE_FILE) logs -f trino

dbt-build:
	docker compose -f $(COMPOSE_FILE) --profile tools run --rm dbt build

dbt-test:
	docker compose -f $(COMPOSE_FILE) --profile tools run --rm dbt test

dbt-debug:
	docker compose -f $(COMPOSE_FILE) --profile tools run --rm dbt debug

dbt-source-freshness:
	docker compose -f $(COMPOSE_FILE) --profile tools run --rm dbt source freshness

analytics-integration-test:
	./dbt/scripts/integration-test.sh

spark-build:
	docker compose -f $(COMPOSE_FILE) --profile tools build spark

spark-test: spark-build
	docker compose -f $(COMPOSE_FILE) --profile tools run --rm spark \
		/opt/spark/tests/run_tests.py

spark-backfill: spark-build
	test -n "$(INPUT)"
	docker compose -f $(COMPOSE_FILE) --profile tools run --rm spark \
		/opt/spark/jobs/backfill.py --input "$(INPUT)" --format "$(or $(FORMAT),json)"

spark-reconcile: spark-build
	docker compose -f $(COMPOSE_FILE) --profile tools run --rm spark \
		/opt/spark/jobs/reconcile.py

spark-maintain: spark-build
	docker compose -f $(COMPOSE_FILE) --profile tools run --rm spark \
		/opt/spark/jobs/maintenance.py --table "$(or $(TABLE),silver.stock_trades)"

spark-integration-test:
	./spark/scripts/integration-test.sh

airflow-build:
	docker compose -f $(COMPOSE_FILE) --profile tools --profile orchestration build \
		spark dbt airflow-init

airflow-init: airflow-build
	docker compose -f $(COMPOSE_FILE) --profile orchestration up airflow-init

airflow-up: airflow-init
	docker compose -f $(COMPOSE_FILE) --profile orchestration up -d \
		airflow-api-server airflow-scheduler airflow-dag-processor airflow-worker

airflow-down:
	docker compose -f $(COMPOSE_FILE) --profile orchestration stop \
		airflow-api-server airflow-scheduler airflow-dag-processor airflow-worker \
		airflow-postgres airflow-redis

airflow-test: airflow-build
	docker compose -f $(COMPOSE_FILE) --profile orchestration run --rm \
		--no-deps airflow-worker python -m unittest discover -s /opt/airflow/tests -v

airflow-dags:
	docker exec stock-platform-airflow-scheduler airflow dags list

airflow-logs:
	docker compose -f $(COMPOSE_FILE) --profile orchestration logs -f \
		airflow-api-server airflow-scheduler airflow-dag-processor airflow-worker

airflow-integration-test:
	./airflow/scripts/integration-test.sh

observability-up:
	docker compose -f $(COMPOSE_FILE) --profile observability up -d \
		kafka-exporter airflow-statsd-exporter data-freshness-exporter prometheus grafana

observability-down:
	docker compose -f $(COMPOSE_FILE) --profile observability stop \
		kafka-exporter airflow-statsd-exporter data-freshness-exporter prometheus grafana

observability-logs:
	docker compose -f $(COMPOSE_FILE) --profile observability logs -f \
		kafka-exporter airflow-statsd-exporter data-freshness-exporter prometheus grafana

observability-test:
	./observability/scripts/integration-test.sh

superset-build:
	docker compose -f $(COMPOSE_FILE) --profile analytics-dashboard build \
		superset-init superset superset-bootstrap

superset-up: superset-build
	docker compose -f $(COMPOSE_FILE) --profile analytics-dashboard up -d superset

superset-bootstrap:
	docker compose -f $(COMPOSE_FILE) --profile analytics-dashboard run --rm superset-bootstrap

superset-down:
	docker compose -f $(COMPOSE_FILE) --profile analytics-dashboard stop \
		superset superset-postgres

superset-logs:
	docker compose -f $(COMPOSE_FILE) --profile analytics-dashboard logs -f superset

superset-test:
	./superset/scripts/integration-test.sh

env-init:
	./scripts/generate-local-env.sh

health:
	./scripts/health-check.sh

e2e-test:
	./scripts/end-to-end-test.sh

performance-smoke:
	./scripts/performance-smoke-test.sh

cleanup:
	./scripts/cleanup.sh

cleanup-volumes:
	./scripts/cleanup.sh --volumes

ci-local: lint test flink-test
	python3 -m compileall -q producer airflow observability spark superset
	docker compose -f $(COMPOSE_FILE) config --quiet
	find . -path './.git' -prune -o -name '*.sh' -type f -print0 | \
		xargs -0 -n1 bash -n
	python3 -m json.tool observability/grafana/dashboards/platform-overview.json >/dev/null
