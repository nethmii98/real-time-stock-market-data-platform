COMPOSE_FILE := infrastructure/docker/docker-compose.yml
PYTHON := python

.PHONY: install up down restart logs ps topics consume run test lint format check

install:
	$(PYTHON) -m pip install -r producer/requirements.txt

up:
	docker compose -f $(COMPOSE_FILE) up -d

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