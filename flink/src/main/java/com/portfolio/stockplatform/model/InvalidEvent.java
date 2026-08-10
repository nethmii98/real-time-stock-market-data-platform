package com.portfolio.stockplatform.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.Serializable;
import java.time.Instant;

public record InvalidEvent(
        @JsonProperty("error_type")
        String errorType,

        @JsonProperty("error_message")
        String errorMessage,

        @JsonProperty("failed_at")
        Instant failedAt,

        @JsonProperty("source_topic")
        String sourceTopic,

        @JsonProperty("raw_payload")
        JsonNode rawPayload,

        @JsonProperty("raw_value")
        String rawValue
) implements Serializable {
    public String kafkaKey() {
        if (rawPayload != null && rawPayload.isObject()) {
            JsonNode symbol = rawPayload.get("symbol");
            if (symbol != null && symbol.isTextual() && !symbol.asText().isBlank()) {
                return symbol.asText().trim().toUpperCase();
            }
        }
        return "unknown";
    }
}
