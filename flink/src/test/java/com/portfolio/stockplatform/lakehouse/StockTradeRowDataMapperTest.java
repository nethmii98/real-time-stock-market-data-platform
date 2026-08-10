package com.portfolio.stockplatform.lakehouse;

import com.portfolio.stockplatform.model.StockTrade;
import org.apache.flink.table.data.RowData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class StockTradeRowDataMapperTest {
    @Test
    void mapsTradeToStableIcebergFieldOrder() throws Exception {
        StockTrade trade = new StockTrade();
        trade.setEventId("event-1"); trade.setEventType("trade"); trade.setSymbol("AAPL");
        trade.setPrice(new BigDecimal("123.456789")); trade.setSize(new BigDecimal("2"));
        trade.setSourceTimestamp(Instant.parse("2026-08-10T07:00:00Z"));
        trade.setIngestedAt(Instant.parse("2026-08-10T07:00:01Z"));
        trade.setProcessedAt(Instant.parse("2026-08-10T07:00:02Z"));
        trade.setSource("test"); trade.setSchemaVersion(1);
        RowData row = new StockTradeRowDataMapper().map(trade);
        assertThat(row.getArity()).isEqualTo(13);
        assertThat(row.getString(0).toString()).isEqualTo("event-1");
        assertThat(row.getString(2).toString()).isEqualTo("AAPL");
        assertThat(row.getDecimal(3, 18, 6).toBigDecimal())
                .isEqualByComparingTo("123.456789");
    }
}
