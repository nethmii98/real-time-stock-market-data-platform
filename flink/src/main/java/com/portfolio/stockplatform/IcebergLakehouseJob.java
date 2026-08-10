package com.portfolio.stockplatform;

import com.portfolio.stockplatform.config.IcebergJobConfig;
import com.portfolio.stockplatform.lakehouse.IcebergTables;
import com.portfolio.stockplatform.lakehouse.IcebergCatalogFactory;
import com.portfolio.stockplatform.lakehouse.StockTradeRowDataMapper;
import com.portfolio.stockplatform.lakehouse.ValidatedTradeDeserializer;
import com.portfolio.stockplatform.model.StockTrade;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.api.common.serialization.SimpleStringSchema;
import org.apache.flink.connector.kafka.source.KafkaSource;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.flink.core.execution.CheckpointingMode;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.apache.flink.table.data.RowData;
import org.apache.flink.table.runtime.typeutils.InternalTypeInfo;
import org.apache.iceberg.Table;
import org.apache.iceberg.catalog.Catalog;
import org.apache.iceberg.catalog.TableIdentifier;
import org.apache.iceberg.flink.CatalogLoader;
import org.apache.iceberg.flink.FlinkSchemaUtil;
import org.apache.iceberg.flink.TableLoader;
import org.apache.iceberg.flink.sink.FlinkSink;

public class IcebergLakehouseJob {
    public static void main(String[] args) throws Exception {
        IcebergJobConfig config = IcebergJobConfig.fromEnvironment();
        CatalogLoader catalogLoader = IcebergCatalogFactory.loader(config);
        Catalog catalog = catalogLoader.loadCatalog();
        IcebergTables.ensureTables(catalog);

        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.enableCheckpointing(config.checkpointIntervalMs(), CheckpointingMode.EXACTLY_ONCE);
        env.getCheckpointConfig().setMaxConcurrentCheckpoints(1);
        KafkaSource<String> source = KafkaSource.<String>builder()
                .setBootstrapServers(config.bootstrapServers())
                .setTopics(config.inputTopic())
                .setGroupId(config.consumerGroup())
                .setStartingOffsets(OffsetsInitializer.committedOffsets(
                        org.apache.kafka.clients.consumer.OffsetResetStrategy.EARLIEST))
                .setValueOnlyDeserializer(new SimpleStringSchema())
                .build();
        DataStream<StockTrade> trades = env.fromSource(source,
                        WatermarkStrategy.noWatermarks(), "validated-trades-source")
                .uid("validated-trades-source")
                .map(new ValidatedTradeDeserializer())
                .name("deserialize-validated-trades")
                .uid("deserialize-validated-trades");

        append(trades, catalog, catalogLoader, IcebergTables.BRONZE_TRADES,
                "bronze-stock-trades");
        append(trades, catalog, catalogLoader, IcebergTables.SILVER_TRADES,
                "silver-stock-trades");
        env.execute("Iceberg Lakehouse Writer");
    }

    private static void append(DataStream<StockTrade> trades, Catalog catalog,
            CatalogLoader catalogLoader, TableIdentifier identifier, String uidPrefix) {
        Table table = IcebergTables.load(catalog, identifier);
        var rowType = FlinkSchemaUtil.convert(IcebergTables.TRADE_SCHEMA);
        TableLoader tableLoader = TableLoader.fromCatalog(catalogLoader, identifier);
        FlinkSink.builderFor(trades, new StockTradeRowDataMapper(), InternalTypeInfo.of(rowType))
                .table(table)
                .tableLoader(tableLoader)
                .uidPrefix(uidPrefix)
                .append();
    }
}
