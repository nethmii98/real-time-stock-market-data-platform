package com.portfolio.stockplatform.metrics;

import com.portfolio.stockplatform.model.MinuteMetric;

import org.apache.flink.streaming.api.functions.windowing.ProcessWindowFunction;
import org.apache.flink.streaming.api.windowing.windows.TimeWindow;
import org.apache.flink.util.Collector;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

public class MinuteWindowFunction
        extends ProcessWindowFunction<
                MinuteAccumulator,
                MinuteMetric,
                String,
                TimeWindow
        > {

    @Override
    public void process(
            String symbol,
            Context context,
            Iterable<MinuteAccumulator> accumulators,
            Collector<MinuteMetric> output
    ) {
        MinuteAccumulator accumulator =
                accumulators.iterator().next();

        BigDecimal averagePrice =
                accumulator.getTotalPrice().divide(
                        BigDecimal.valueOf(
                                accumulator.getTradeCount()
                        ),
                        8,
                        RoundingMode.HALF_UP
                );

        BigDecimal vwap =
                accumulator.getTotalNotional().divide(
                        accumulator.getTotalVolume(),
                        8,
                        RoundingMode.HALF_UP
                );

        MinuteMetric metric = new MinuteMetric(
                symbol,
                Instant.ofEpochMilli(
                        context.window().getStart()
                ),
                Instant.ofEpochMilli(
                        context.window().getEnd()
                ),
                accumulator.getOpenPrice(),
                accumulator.getHighPrice(),
                accumulator.getLowPrice(),
                accumulator.getClosePrice(),
                averagePrice,
                vwap,
                accumulator.getTradeCount(),
                accumulator.getTotalVolume(),
                Instant.now(),
                1
        );

        output.collect(metric);
    }
}