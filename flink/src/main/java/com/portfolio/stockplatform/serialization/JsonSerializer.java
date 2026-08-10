package com.portfolio.stockplatform.serialization;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.portfolio.stockplatform.model.InvalidEvent;
import com.portfolio.stockplatform.model.StockTrade;
import com.portfolio.stockplatform.model.MinuteMetric;

public final class JsonSerializer {

    private static final ObjectMapper OBJECT_MAPPER =
            createObjectMapper();

    private JsonSerializer() {
        
    }

    public static String serializeTrade(StockTrade trade) {
        return writeValue(trade);
    }

    public static String serializeInvalidEvent(
            InvalidEvent invalidEvent
    ) {
        return writeValue(invalidEvent);
    }

    public static String serializeMinuteMetric(MinuteMetric metric) {
        return writeValue(metric);
    }

    private static String writeValue(Object value) {
        try {
            return OBJECT_MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Unable to serialize event as JSON",
                    exception
            );
        }
    }

    private static ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }
}
