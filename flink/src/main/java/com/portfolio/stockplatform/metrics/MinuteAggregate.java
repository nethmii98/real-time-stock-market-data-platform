package com.portfolio.stockplatform.metrics;

import com.portfolio.stockplatform.model.StockTrade;

import org.apache.flink.api.common.functions.AggregateFunction;

import java.math.BigDecimal;

public class MinuteAggregate
        implements AggregateFunction<
                StockTrade,
                MinuteAccumulator,
                MinuteAccumulator
        > {

    @Override
    public MinuteAccumulator createAccumulator() {
        return new MinuteAccumulator();
    }

    @Override
    public MinuteAccumulator add(
            StockTrade trade,
            MinuteAccumulator accumulator
    ) {
        BigDecimal price = trade.getPrice();
        BigDecimal size = trade.getSize();

        accumulator.setTradeCount(
                accumulator.getTradeCount() + 1
        );

        accumulator.setTotalVolume(
                accumulator.getTotalVolume().add(size)
        );

        accumulator.setTotalPrice(
                accumulator.getTotalPrice().add(price)
        );

        accumulator.setTotalNotional(
                accumulator.getTotalNotional().add(
                        price.multiply(size)
                )
        );

        updateHighAndLow(accumulator, price);
        updateOpenAndClose(accumulator, trade);

        return accumulator;
    }

    private static void updateHighAndLow(
            MinuteAccumulator accumulator,
            BigDecimal price
    ) {
        if (accumulator.getHighPrice() == null ||
                price.compareTo(accumulator.getHighPrice()) > 0) {
            accumulator.setHighPrice(price);
        }

        if (accumulator.getLowPrice() == null ||
                price.compareTo(accumulator.getLowPrice()) < 0) {
            accumulator.setLowPrice(price);
        }
    }

    private static void updateOpenAndClose(
            MinuteAccumulator accumulator,
            StockTrade trade
    ) {
        long timestamp =
                trade.getSourceTimestamp().toEpochMilli();

        if (timestamp < accumulator.getEarliestTimestamp()) {
            accumulator.setEarliestTimestamp(timestamp);
            accumulator.setOpenPrice(trade.getPrice());
        }

        if (timestamp >= accumulator.getLatestTimestamp()) {
            accumulator.setLatestTimestamp(timestamp);
            accumulator.setClosePrice(trade.getPrice());
        }
    }

    @Override
    public MinuteAccumulator getResult(
            MinuteAccumulator accumulator
    ) {
        return accumulator;
    }

    @Override
    public MinuteAccumulator merge(
            MinuteAccumulator first,
            MinuteAccumulator second
    ) {
        MinuteAccumulator merged = new MinuteAccumulator();

        merged.setTradeCount(
                first.getTradeCount() + second.getTradeCount()
        );

        merged.setTotalVolume(
                first.getTotalVolume().add(
                        second.getTotalVolume()
                )
        );

        merged.setTotalPrice(
                first.getTotalPrice().add(
                        second.getTotalPrice()
                )
        );

        merged.setTotalNotional(
                first.getTotalNotional().add(
                        second.getTotalNotional()
                )
        );

        mergeHighAndLow(merged, first, second);
        mergeOpenAndClose(merged, first, second);

        return merged;
    }

    private static void mergeHighAndLow(
            MinuteAccumulator merged,
            MinuteAccumulator first,
            MinuteAccumulator second
    ) {
        BigDecimal firstHigh = first.getHighPrice();
        BigDecimal secondHigh = second.getHighPrice();

        if (firstHigh == null) {
            merged.setHighPrice(secondHigh);
        } else if (secondHigh == null) {
            merged.setHighPrice(firstHigh);
        } else {
            merged.setHighPrice(
                    firstHigh.max(secondHigh)
            );
        }

        BigDecimal firstLow = first.getLowPrice();
        BigDecimal secondLow = second.getLowPrice();

        if (firstLow == null) {
            merged.setLowPrice(secondLow);
        } else if (secondLow == null) {
            merged.setLowPrice(firstLow);
        } else {
            merged.setLowPrice(
                    firstLow.min(secondLow)
            );
        }
    }

    private static void mergeOpenAndClose(
            MinuteAccumulator merged,
            MinuteAccumulator first,
            MinuteAccumulator second
    ) {
        if (first.getEarliestTimestamp() <=
                second.getEarliestTimestamp()) {
            merged.setEarliestTimestamp(
                    first.getEarliestTimestamp()
            );
            merged.setOpenPrice(first.getOpenPrice());
        } else {
            merged.setEarliestTimestamp(
                    second.getEarliestTimestamp()
            );
            merged.setOpenPrice(second.getOpenPrice());
        }

        if (first.getLatestTimestamp() >
                second.getLatestTimestamp()) {
            merged.setLatestTimestamp(
                    first.getLatestTimestamp()
            );
            merged.setClosePrice(first.getClosePrice());
        } else {
            merged.setLatestTimestamp(
                    second.getLatestTimestamp()
            );
            merged.setClosePrice(second.getClosePrice());
        }
    }
}