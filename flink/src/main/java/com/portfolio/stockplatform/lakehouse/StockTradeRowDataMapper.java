package com.portfolio.stockplatform.lakehouse;

import com.portfolio.stockplatform.model.StockTrade;
import org.apache.flink.api.common.functions.MapFunction;
import org.apache.flink.table.data.DecimalData;
import org.apache.flink.table.data.GenericRowData;
import org.apache.flink.table.data.RowData;
import org.apache.flink.table.data.StringData;
import org.apache.flink.table.data.TimestampData;

import java.time.Instant;

public class StockTradeRowDataMapper implements MapFunction<StockTrade, RowData> {
    @Override
    public RowData map(StockTrade trade) {
        GenericRowData row = new GenericRowData(13);
        row.setField(0, StringData.fromString(trade.getEventId()));
        row.setField(1, StringData.fromString(trade.getEventType()));
        row.setField(2, StringData.fromString(trade.getSymbol()));
        row.setField(3, DecimalData.fromBigDecimal(trade.getPrice(), 18, 6));
        row.setField(4, DecimalData.fromBigDecimal(trade.getSize(), 18, 6));
        row.setField(5, stringOrNull(trade.getExchange()));
        row.setField(6, TimestampData.fromInstant(trade.getSourceTimestamp()));
        row.setField(7, TimestampData.fromInstant(trade.getIngestedAt()));
        row.setField(8, TimestampData.fromInstant(trade.getProcessedAt()));
        row.setField(9, StringData.fromString(trade.getSource()));
        row.setField(10, stringOrNull(trade.getFeed()));
        row.setField(11, trade.getSchemaVersion());
        row.setField(12, TimestampData.fromInstant(Instant.now()));
        return row;
    }

    private static StringData stringOrNull(String value) {
        return value == null ? null : StringData.fromString(value);
    }
}
