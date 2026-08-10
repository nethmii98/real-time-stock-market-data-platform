package com.portfolio.stockplatform.validation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TradeParsingAndValidationFunctionTest {
    private final TradeParsingAndValidationFunction function =
            new TradeParsingAndValidationFunction("market.stock.trades.v1");

    @Test
    void parsesAndNormalizesAValidTrade() {
        var result = function.parse(validJson());
        assertThat(result.errorType()).isNull();
        assertThat(result.trade().getEventId()).isEqualTo("event-1");
        assertThat(result.trade().getSymbol()).isEqualTo("AAPL");
        assertThat(result.trade().getProcessedAt()).isNotNull();
    }

    @Test
    void handlesMalformedJsonWithoutThrowing() {
        var result = function.parse("not-json");
        assertThat(result.trade()).isNull();
        assertThat(result.errorType()).isEqualTo("DESERIALIZATION_ERROR");
    }

    @Test
    void reportsRequiredFieldValidationErrors() {
        var result = function.parse("{}");
        assertThat(result.errorType()).isEqualTo("VALIDATION_ERROR");
        assertThat(result.errorMessage()).contains("event_id", "symbol", "source_timestamp");
    }

    private static String validJson() {
        return "{\"event_id\":\"event-1\",\"event_type\":\"trade\","
                + "\"symbol\":\" aapl \",\"price\":100.5,\"size\":2,"
                + "\"source_timestamp\":\"2026-08-07T12:00:10Z\","
                + "\"ingested_at\":\"2026-08-07T12:00:11Z\","
                + "\"source\":\"test\",\"schema_version\":1}";
    }
}
