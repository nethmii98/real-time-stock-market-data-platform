package com.portfolio.stockplatform.validation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.portfolio.stockplatform.model.InvalidEvent;
import com.portfolio.stockplatform.model.StockTrade;
import org.apache.flink.api.common.functions.OpenContext;
import org.apache.flink.streaming.api.functions.ProcessFunction;
import org.apache.flink.util.Collector;
import org.apache.flink.util.OutputTag;

import java.time.Instant;
import java.util.List;

public class TradeParsingAndValidationFunction
        extends ProcessFunction<String, StockTrade> {

    public static final OutputTag<InvalidEvent> INVALID_EVENTS =
            new OutputTag<InvalidEvent>("invalid-trade-events") {
            };

    private final String sourceTopic;

    private transient ObjectMapper objectMapper;

    public TradeParsingAndValidationFunction(String sourceTopic) {
        if (sourceTopic == null || sourceTopic.isBlank()) {
            throw new IllegalArgumentException(
                    "sourceTopic must not be empty"
            );
        }

        this.sourceTopic = sourceTopic;
    }

    @Override
    public void open(OpenContext openContext) {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }

    @Override
    public void processElement(
            String rawValue,
            Context context,
            Collector<StockTrade> output
    ) {
        ParseResult result = parse(rawValue);
        if (result.trade() != null) {
            output.collect(result.trade());
            return;
        }
        emitInvalid(context, result.errorType(), result.errorMessage(),
                result.rawPayload(), rawValue);
    }

    ParseResult parse(String rawValue) {
        if (objectMapper == null) {
            objectMapper = new ObjectMapper();
            objectMapper.registerModule(new JavaTimeModule());
        }
        if (rawValue == null || rawValue.isBlank()) {
            return ParseResult.error("DESERIALIZATION_ERROR",
                    "Kafka message value must not be empty", null);
        }

        JsonNode rawPayload;

        /*
         * First parse into JsonNode so valid JSON can be preserved
         * in dead-letter records when business validation fails.
         */
        try {
            rawPayload = objectMapper.readTree(rawValue);
        } catch (Exception exception) {
            return ParseResult.error("DESERIALIZATION_ERROR", safeMessage(exception), null);
        }

        if (rawPayload == null || !rawPayload.isObject()) {
            return ParseResult.error("DESERIALIZATION_ERROR",
                    "Payload must be a JSON object", rawPayload);
        }

        StockTrade trade;

        /*
         * JSON may be syntactically valid but incompatible with
         * StockTrade, such as price being an object.
         */
        try {
            trade = objectMapper.treeToValue(
                    rawPayload,
                    StockTrade.class
            );
        } catch (Exception exception) {
            return ParseResult.error("DESERIALIZATION_ERROR",
                    safeMessage(exception), rawPayload);
        }

        List<String> validationErrors =
                TradeValidator.validate(trade);

        if (!validationErrors.isEmpty()) {
            return ParseResult.error("VALIDATION_ERROR",
                    String.join("; ", validationErrors), rawPayload);
        }

        trade.setSymbol(
                trade.getSymbol().trim().toUpperCase()
        );
        trade.setProcessedAt(Instant.now());

        return ParseResult.success(trade, rawPayload);
    }

    record ParseResult(StockTrade trade, String errorType,
            String errorMessage, JsonNode rawPayload) {
        static ParseResult success(StockTrade trade, JsonNode payload) {
            return new ParseResult(trade, null, null, payload);
        }
        static ParseResult error(String type, String message, JsonNode payload) {
            return new ParseResult(null, type, message, payload);
        }
    }

    private void emitInvalid(
            Context context,
            String errorType,
            String errorMessage,
            JsonNode rawPayload,
            String rawValue
    ) {
        InvalidEvent invalidEvent = new InvalidEvent(
                errorType,
                errorMessage,
                Instant.now(),
                sourceTopic,
                rawPayload,
                rawValue
        );

        context.output(INVALID_EVENTS, invalidEvent);
    }

    private static String safeMessage(Exception exception) {
        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            return exception.getClass().getSimpleName();
        }

        
        int maximumLength = 500;

        if (message.length() <= maximumLength) {
            return message;
        }

        return message.substring(0, maximumLength);
    }
}
