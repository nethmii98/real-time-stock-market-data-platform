FROM apache/spark:4.1.3-scala2.13-java17-python3-ubuntu

ARG ICEBERG_VERSION=1.11.0

USER root
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && curl -fsSL -o /opt/spark/jars/iceberg-spark-runtime.jar \
       "https://repo1.maven.org/maven2/org/apache/iceberg/iceberg-spark-runtime-4.1_2.13/${ICEBERG_VERSION}/iceberg-spark-runtime-4.1_2.13-${ICEBERG_VERSION}.jar" \
    && curl -fsSL -o /opt/spark/jars/iceberg-aws-bundle.jar \
       "https://repo1.maven.org/maven2/org/apache/iceberg/iceberg-aws-bundle/${ICEBERG_VERSION}/iceberg-aws-bundle-${ICEBERG_VERSION}.jar" \
    && rm -rf /var/lib/apt/lists/*

COPY jobs /opt/spark/jobs
COPY tests /opt/spark/tests
RUN chmod +x /opt/spark/jobs/*.py

USER spark
WORKDIR /opt/spark/work-dir
ENTRYPOINT ["/opt/spark/bin/spark-submit"]
