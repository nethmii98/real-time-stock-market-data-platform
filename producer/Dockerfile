FROM python:3.13.6

ENV PYTHONDONTWRITEBYTECODE=1
ENV PYTHONUNBUFFERED=1

WORKDIR /app

COPY producer/requirements.txt /app/producer/requirements.txt

RUN pip3 install --no-cache-dir \
    -r /app/producer/requirements.txt

COPY producer /app/producer

CMD ["python", "-m", "producer.src.main"]