package com.portfolio.stockplatform.serialization;

import org.apache.flink.connector.kafka.sink.KafkaRecordSerializationSchema;
import org.apache.kafka.clients.producer.ProducerRecord;

import java.nio.charset.StandardCharsets;
import java.util.function.Function;
import java.io.Serializable;

public final class KeyedJsonKafkaSerializationSchema<T>
        implements KafkaRecordSerializationSchema<T> {
    private final String topic;
    private final SerializableFunction<T, String> keyExtractor;
    private final SerializableFunction<T, String> serializer;

    public KeyedJsonKafkaSerializationSchema(String topic,
            SerializableFunction<T, String> keyExtractor,
            SerializableFunction<T, String> serializer) {
        this.topic = topic;
        this.keyExtractor = keyExtractor;
        this.serializer = serializer;
    }

    @Override
    public ProducerRecord<byte[], byte[]> serialize(
            T event, KafkaSinkContext context, Long timestamp) {
        return new ProducerRecord<>(topic, null, timestamp,
                keyExtractor.apply(event).getBytes(StandardCharsets.UTF_8),
                serializer.apply(event).getBytes(StandardCharsets.UTF_8));
    }

    @FunctionalInterface
    public interface SerializableFunction<T, R> extends Function<T, R>, Serializable {
    }
}
