package com.portfolio.stockplatform.processing;

import com.portfolio.stockplatform.model.StockTrade;

import org.apache.flink.api.common.functions.OpenContext;
import org.apache.flink.api.common.state.StateTtlConfig;
import org.apache.flink.api.common.state.ValueState;
import org.apache.flink.api.common.state.ValueStateDescriptor;
import java.time.Duration;
import org.apache.flink.streaming.api.functions.KeyedProcessFunction;
import org.apache.flink.util.Collector;


public class DeduplicationFunction
        extends KeyedProcessFunction<String, StockTrade, StockTrade> {

    private final Duration ttl;

    private transient ValueState<Boolean> seen;

    public DeduplicationFunction(Duration ttl) {
        this.ttl = ttl;
    }

    @Override
    public void open(OpenContext openContext) throws Exception {
        StateTtlConfig ttlConfig =
                StateTtlConfig
                        .newBuilder(
                                Duration.ofMillis(ttl.toMillis())
                        )
                        .setUpdateType(
                                StateTtlConfig.UpdateType.OnCreateAndWrite
                        )
                        .setStateVisibility(
                                StateTtlConfig.StateVisibility
                                        .NeverReturnExpired
                        )
                        .build();

        ValueStateDescriptor<Boolean> descriptor =
                new ValueStateDescriptor<>(
                        "seen-event",
                        Boolean.class
                );

        descriptor.enableTimeToLive(ttlConfig);

        seen = getRuntimeContext().getState(descriptor);
    }

    @Override
    public void processElement(
            StockTrade trade,
            Context context,
            Collector<StockTrade> output
    ) throws Exception {

        if (isDuplicate(seen.value())) {
            getRuntimeContext()
                    .getMetricGroup()
                    .counter("duplicate_events")
                    .inc();

            return;
        }

        seen.update(true);
        output.collect(trade);
    }

    static boolean isDuplicate(Boolean seenValue) {
        return Boolean.TRUE.equals(seenValue);
    }
}
