package com.portfolio.stockplatform.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

public record MinuteMetric(
        String symbol,

        @JsonProperty("window_start")
        Instant windowStart,

        @JsonProperty("window_end")
        Instant windowEnd,

        @JsonProperty("open_price")
        BigDecimal openPrice,

        @JsonProperty("high_price")
        BigDecimal highPrice,

        @JsonProperty("low_price")
        BigDecimal lowPrice,

        @JsonProperty("close_price")
        BigDecimal closePrice,

        @JsonProperty("average_price")
        BigDecimal averagePrice,

        BigDecimal vwap,

        @JsonProperty("trade_count")
        long tradeCount,

        @JsonProperty("total_volume")
        BigDecimal totalVolume,

        @JsonProperty("calculated_at")
        Instant calculatedAt,

        @JsonProperty("schema_version")
        int schemaVersion
) implements Serializable {
}