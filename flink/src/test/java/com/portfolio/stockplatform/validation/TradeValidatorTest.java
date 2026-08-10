package com.portfolio.stockplatform.validation;

import com.portfolio.stockplatform.model.StockTrade;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TradeValidatorTest {

    @Test
    void acceptsValidTrade() {
        StockTrade trade = validTrade();

        List<String> errors = TradeValidator.validate(trade);

        assertThat(errors).isEmpty();
    }

    @Test
    void rejectsNegativePrice() {
        StockTrade trade = validTrade();
        trade.setPrice(new BigDecimal("-10"));

        List<String> errors = TradeValidator.validate(trade);

        assertThat(errors)
                .contains("price must be greater than zero");
    }

    @Test
    void rejectsZeroSize() {
        StockTrade trade = validTrade();
        trade.setSize(BigDecimal.ZERO);

        List<String> errors = TradeValidator.validate(trade);

        assertThat(errors)
                .contains("size must be greater than zero");
    }

    @Test
    void rejectsUnsupportedSchemaVersion() {
        StockTrade trade = validTrade();
        trade.setSchemaVersion(99);

        List<String> errors = TradeValidator.validate(trade);

        assertThat(errors)
                .contains("unsupported schema_version: 99");
    }

    @Test
    void reportsSeveralErrorsTogether() {
        StockTrade trade = new StockTrade();

        List<String> errors = TradeValidator.validate(trade);

        assertThat(errors).contains(
                "event_id must not be empty",
                "event_type must equal trade",
                "symbol must not be empty",
                "price is required",
                "size is required",
                "source_timestamp must be valid",
                "ingested_at must be valid",
                "source must not be empty",
                "schema_version is required"
        );
    }

    private static StockTrade validTrade() {
        StockTrade trade = new StockTrade();

        trade.setEventId("AAPL-test-1");
        trade.setEventType("trade");
        trade.setSymbol("AAPL");
        trade.setPrice(new BigDecimal("184.52"));
        trade.setSize(new BigDecimal("100"));
        trade.setExchange("V");
        trade.setSourceTimestamp(
                Instant.parse("2026-08-04T09:00:01Z")
        );
        trade.setIngestedAt(
                Instant.parse("2026-08-04T09:00:02Z")
        );
        trade.setSource("alpaca");
        trade.setFeed("iex");
        trade.setSchemaVersion(1);

        return trade;
    }
}