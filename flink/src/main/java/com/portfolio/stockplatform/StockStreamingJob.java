package com.portfolio.stockplatform;

import com.portfolio.stockplatform.config.FlinkJobConfig;
import com.portfolio.stockplatform.metrics.MinuteAggregate;
import com.portfolio.stockplatform.metrics.MinuteWindowFunction;
import com.portfolio.stockplatform.model.InvalidEvent;
import com.portfolio.stockplatform.model.MinuteMetric;
import com.portfolio.stockplatform.model.StockTrade;
import com.portfolio.stockplatform.processing.DeduplicationFunction;
import com.portfolio.stockplatform.serialization.JsonSerializer;
import com.portfolio.stockplatform.serialization.KeyedJsonKafkaSerializationSchema;
import com.portfolio.stockplatform.validation.TradeParsingAndValidationFunction;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.api.common.serialization.SimpleStringSchema;
import org.apache.flink.configuration.CheckpointingOptions;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.configuration.RestartStrategyOptions;
import org.apache.flink.connector.base.DeliveryGuarantee;
import org.apache.flink.connector.kafka.sink.KafkaSink;
import org.apache.flink.connector.kafka.source.KafkaSource;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.flink.core.execution.CheckpointingMode;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.datastream.SingleOutputStreamOperator;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.apache.flink.streaming.api.windowing.assigners.TumblingEventTimeWindows;
import org.apache.kafka.clients.consumer.OffsetResetStrategy;

import java.time.Duration;
import java.util.Properties;
import com.portfolio.stockplatform.serialization.KeyedJsonKafkaSerializationSchema.SerializableFunction;

public class StockStreamingJob {
    public static void main(String[] args) throws Exception {
        FlinkJobConfig config = FlinkJobConfig.fromEnvironment();
        Configuration flinkConfiguration = new Configuration();
        flinkConfiguration.set(CheckpointingOptions.CHECKPOINTS_DIRECTORY,
                config.checkpointStorage());
        flinkConfiguration.set(RestartStrategyOptions.RESTART_STRATEGY, "fixed-delay");
        flinkConfiguration.set(RestartStrategyOptions.RESTART_STRATEGY_FIXED_DELAY_ATTEMPTS,
                config.restartAttempts());
        flinkConfiguration.set(RestartStrategyOptions.RESTART_STRATEGY_FIXED_DELAY_DELAY,
                config.restartDelay());
        StreamExecutionEnvironment env =
                StreamExecutionEnvironment.getExecutionEnvironment(flinkConfiguration);
        env.enableCheckpointing(config.checkpointIntervalMs(), CheckpointingMode.EXACTLY_ONCE);
        env.getCheckpointConfig().setCheckpointTimeout(config.checkpointTimeoutMs());
        env.getCheckpointConfig().setMinPauseBetweenCheckpoints(config.checkpointMinPauseMs());
        env.getCheckpointConfig().setMaxConcurrentCheckpoints(1);

        DataStream<String> rawStream = env.fromSource(createKafkaSource(config),
                WatermarkStrategy.noWatermarks(), "stock-trade-source")
                .uid("stock-trade-source");
        SingleOutputStreamOperator<StockTrade> validTrades = rawStream
                .process(new TradeParsingAndValidationFunction(config.inputTopic()))
                .name("parse-and-validate-trades").uid("parse-and-validate-trades");
        DataStream<InvalidEvent> invalidTrades = validTrades.getSideOutput(
                TradeParsingAndValidationFunction.INVALID_EVENTS);
        SingleOutputStreamOperator<StockTrade> deduplicatedTrades = validTrades
                .keyBy(StockTrade::getEventId)
                .process(new DeduplicationFunction(config.deduplicationTtl()))
                .name("deduplicate-trades").uid("deduplicate-trades");
        WatermarkStrategy<StockTrade> watermarks = WatermarkStrategy
                .<StockTrade>forBoundedOutOfOrderness(config.watermarkDelay())
                .withTimestampAssigner((trade, prior) -> trade.getSourceTimestamp().toEpochMilli())
                .withIdleness(config.idlePartitionTimeout());
        DataStream<StockTrade> eventTimeTrades = deduplicatedTrades
                .assignTimestampsAndWatermarks(watermarks)
                .name("assign-event-time-watermarks").uid("assign-event-time-watermarks");
        SingleOutputStreamOperator<MinuteMetric> minuteMetrics = eventTimeTrades
                .keyBy(StockTrade::getSymbol)
                .window(TumblingEventTimeWindows.of(Duration.ofMinutes(1)))
                .aggregate(new MinuteAggregate(), new MinuteWindowFunction())
                .name("calculate-one-minute-metrics").uid("calculate-one-minute-metrics");

        eventTimeTrades.sinkTo(createSink(config.bootstrapServers(), config.validTopic(),
                        "stock-trades-valid-v1", StockTrade::getSymbol, JsonSerializer::serializeTrade))
                .name("valid-trades-kafka-sink").uid("valid-trades-kafka-sink");
        invalidTrades.sinkTo(createSink(config.bootstrapServers(), config.invalidTopic(),
                        "stock-trades-invalid-v1", InvalidEvent::kafkaKey,
                        JsonSerializer::serializeInvalidEvent))
                .name("invalid-trades-kafka-sink").uid("invalid-trades-kafka-sink");
        minuteMetrics.sinkTo(createSink(config.bootstrapServers(), config.metricsTopic(),
                        "stock-metrics-1m-v1", MinuteMetric::symbol,
                        JsonSerializer::serializeMinuteMetric))
                .name("minute-metrics-kafka-sink").uid("minute-metrics-kafka-sink");
        env.execute("Stock Streaming Job");
    }

    static KafkaSource<String> createKafkaSource(FlinkJobConfig config) {
        return KafkaSource.<String>builder().setBootstrapServers(config.bootstrapServers())
                .setTopics(config.inputTopic()).setGroupId(config.consumerGroup())
                .setStartingOffsets(OffsetsInitializer.committedOffsets(OffsetResetStrategy.EARLIEST))
                .setValueOnlyDeserializer(new SimpleStringSchema()).build();
    }

    static <T> KafkaSink<T> createSink(String bootstrapServers, String topic,
            String transactionPrefix, SerializableFunction<T, String> keyExtractor,
            SerializableFunction<T, String> serializer) {
        Properties producerProperties = new Properties();
        producerProperties.setProperty("transaction.timeout.ms", "600000");
        return KafkaSink.<T>builder().setBootstrapServers(bootstrapServers)
                .setKafkaProducerConfig(producerProperties)
                .setRecordSerializer(new KeyedJsonKafkaSerializationSchema<>(
                        topic, keyExtractor, serializer))
                .setDeliveryGuarantee(DeliveryGuarantee.EXACTLY_ONCE)
                .setTransactionalIdPrefix(transactionPrefix).build();
    }
}
