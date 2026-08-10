package com.portfolio.stockplatform.config;

import java.util.HashMap;
import java.util.Map;

public record IcebergJobConfig(
        String bootstrapServers,
        String inputTopic,
        String consumerGroup,
        String catalogName,
        String catalogUri,
        String warehouse,
        String s3Endpoint,
        String s3AccessKey,
        String s3SecretKey,
        String s3Region,
        long checkpointIntervalMs
) {
    public static IcebergJobConfig fromEnvironment() {
        Map<String, String> env = System.getenv();
        return new IcebergJobConfig(
                required(env, "FLINK_KAFKA_BOOTSTRAP_SERVERS"),
                value(env, "ICEBERG_INPUT_TOPIC", "market.stock.trades.validated.v1"),
                value(env, "ICEBERG_CONSUMER_GROUP", "iceberg-lakehouse-writer-v1"),
                value(env, "ICEBERG_CATALOG_NAME", "lakehouse"),
                value(env, "ICEBERG_CATALOG_URI", "http://iceberg-rest:8181"),
                value(env, "ICEBERG_WAREHOUSE", "s3://warehouse/iceberg"),
                required(env, "ICEBERG_S3_ENDPOINT"),
                required(env, "MINIO_ROOT_USER"),
                required(env, "MINIO_ROOT_PASSWORD"),
                value(env, "ICEBERG_S3_REGION", "us-east-1"),
                positiveLong(env, "ICEBERG_CHECKPOINT_INTERVAL_MS", 10_000)
        );
    }

    public Map<String, String> catalogProperties() {
        Map<String, String> properties = new HashMap<>();
        properties.put("uri", catalogUri);
        properties.put("warehouse", warehouse);
        properties.put("io-impl", "org.apache.iceberg.aws.s3.S3FileIO");
        properties.put("s3.endpoint", s3Endpoint);
        properties.put("s3.path-style-access", "true");
        properties.put("s3.access-key-id", s3AccessKey);
        properties.put("s3.secret-access-key", s3SecretKey);
        properties.put("client.region", s3Region);
        return properties;
    }

    private static String required(Map<String, String> env, String name) {
        String value = env.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing required environment variable: " + name);
        }
        return value.trim();
    }

    private static String value(Map<String, String> env, String name, String fallback) {
        String value = env.get(name);
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static long positiveLong(Map<String, String> env, String name, long fallback) {
        String raw = env.get(name);
        long value = raw == null || raw.isBlank() ? fallback : Long.parseLong(raw);
        if (value <= 0) {
            throw new IllegalArgumentException(name + " must be greater than zero");
        }
        return value;
    }
}
