package com.portfolio.stockplatform.metrics;

import com.portfolio.stockplatform.model.StockTrade;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class MinuteAggregateTest {
    @Test
    void calculatesOhlcVolumeAverageAndVwapUsingEventTimestamps() {
        MinuteAggregate aggregate = new MinuteAggregate();
        MinuteAccumulator value = aggregate.createAccumulator();
        aggregate.add(trade("102", "2", "2026-08-07T12:00:40Z"), value);
        aggregate.add(trade("100", "1", "2026-08-07T12:00:10Z"), value);
        aggregate.add(trade("98", "3", "2026-08-07T12:00:55Z"), value);

        assertThat(value.getTradeCount()).isEqualTo(3);
        assertThat(value.getTotalVolume()).isEqualByComparingTo("6");
        assertThat(value.getOpenPrice()).isEqualByComparingTo("100");
        assertThat(value.getHighPrice()).isEqualByComparingTo("102");
        assertThat(value.getLowPrice()).isEqualByComparingTo("98");
        assertThat(value.getClosePrice()).isEqualByComparingTo("98");
        assertThat(value.getTotalPrice().divide(BigDecimal.valueOf(3)))
                .isEqualByComparingTo("100");
        assertThat(value.getTotalNotional().divide(value.getTotalVolume(), 8,
                java.math.RoundingMode.HALF_UP)).isEqualByComparingTo("99.66666667");
    }

    private static StockTrade trade(String price, String size, String timestamp) {
        StockTrade trade = new StockTrade();
        trade.setPrice(new BigDecimal(price));
        trade.setSize(new BigDecimal(size));
        trade.setSourceTimestamp(Instant.parse(timestamp));
        return trade;
    }
}
