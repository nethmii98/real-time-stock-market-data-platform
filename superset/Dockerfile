FROM apache/superset:6.1.0
USER root
RUN uv pip install --python /app/.venv/bin/python trino==0.336.0 psycopg2-binary==2.9.10
COPY superset_config.py /app/pythonpath/superset_config.py
USER superset
