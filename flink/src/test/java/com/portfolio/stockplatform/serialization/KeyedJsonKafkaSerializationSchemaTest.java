package com.portfolio.stockplatform.serialization;

import com.portfolio.stockplatform.model.InvalidEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class KeyedJsonKafkaSerializationSchemaTest {
    @Test
    void preservesTopicKeyAndJsonValue() throws Exception {
        InvalidEvent event = new InvalidEvent("VALIDATION_ERROR", "bad", Instant.EPOCH,
                "raw", new ObjectMapper().readTree("{\"symbol\":\" aapl \"}"), "{}");
        var schema = new KeyedJsonKafkaSerializationSchema<InvalidEvent>(
                "invalid", InvalidEvent::kafkaKey, JsonSerializer::serializeInvalidEvent);
        ProducerRecord<byte[], byte[]> record = schema.serialize(event, null, 42L);
        assertThat(record.topic()).isEqualTo("invalid");
        assertThat(new String(record.key(), StandardCharsets.UTF_8)).isEqualTo("AAPL");
        assertThat(new String(record.value(), StandardCharsets.UTF_8)).contains("VALIDATION_ERROR");
    }

    @Test
    void usesStableUnknownKeyWhenSymbolCannotBeRead() {
        InvalidEvent event = new InvalidEvent("DESERIALIZATION_ERROR", "bad", Instant.EPOCH,
                "raw", null, "not-json");
        assertThat(event.kafkaKey()).isEqualTo("unknown");
    }
}
