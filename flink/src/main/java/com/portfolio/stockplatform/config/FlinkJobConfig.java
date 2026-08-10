package com.portfolio.stockplatform.config;

import java.time.Duration;
import java.util.Map;

public record FlinkJobConfig(
        String bootstrapServers,
        String inputTopic,
        String validTopic,
        String invalidTopic,
        String metricsTopic,
        String consumerGroup,
        long checkpointIntervalMs,
        long checkpointTimeoutMs,
        long checkpointMinPauseMs,
        Duration watermarkDelay,
        Duration idlePartitionTimeout,
        Duration deduplicationTtl,
        String checkpointStorage,
        int restartAttempts,
        Duration restartDelay
) {
    public static FlinkJobConfig fromEnvironment() {
        Map<String, String> env = System.getenv();

        return new FlinkJobConfig(
                required(env, "FLINK_KAFKA_BOOTSTRAP_SERVERS"),
                required(env, "FLINK_INPUT_TOPIC"),
                required(env, "FLINK_VALID_OUTPUT_TOPIC"),
                required(env, "FLINK_INVALID_OUTPUT_TOPIC"),
                required(env, "FLINK_METRICS_OUTPUT_TOPIC"),
                required(env, "FLINK_CONSUMER_GROUP"),
                positiveLong(env, "FLINK_CHECKPOINT_INTERVAL_MS", 10_000),
                positiveLong(env, "FLINK_CHECKPOINT_TIMEOUT_MS", 60_000),
                positiveLong(env, "FLINK_CHECKPOINT_MIN_PAUSE_MS", 5_000),
                Duration.ofSeconds(
                        positiveLong(env, "FLINK_WATERMARK_DELAY_SECONDS", 10)
                ),
                Duration.ofSeconds(
                        positiveLong(env, "FLINK_IDLE_PARTITION_SECONDS", 30)
                ),
                Duration.ofHours(positiveLong(env, "FLINK_DEDUP_TTL_HOURS", 24)),
                optional(env, "FLINK_CHECKPOINT_STORAGE", "file:///opt/flink/checkpoints"),
                (int) positiveLong(env, "FLINK_RESTART_ATTEMPTS", 3),
                Duration.ofSeconds(positiveLong(env, "FLINK_RESTART_DELAY_SECONDS", 10))
        );
    }

    private static String optional(Map<String, String> env, String name, String defaultValue) {
        String value = env.get(name);
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private static String required(
            Map<String, String> env,
            String name
    ) {
        String value = env.get(name);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing required environment variable: " + name
            );
        }

        return value.trim();
    }

    private static long positiveLong(
            Map<String, String> env,
            String name,
            long defaultValue
    ) {
        String raw = env.get(name);

        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }

        long value;

        try {
            value = Long.parseLong(raw);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    name + " must be an integer",
                    exception
            );
        }

        if (value <= 0) {
            throw new IllegalArgumentException(
                    name + " must be greater than zero"
            );
        }

        return value;
    }
}
