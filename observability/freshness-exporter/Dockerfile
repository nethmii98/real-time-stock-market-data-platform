FROM python:3.13-slim
WORKDIR /app
RUN pip install --no-cache-dir prometheus-client==0.22.1 requests==2.32.5
COPY freshness_exporter.py .
USER 65534
CMD ["python", "freshness_exporter.py"]

